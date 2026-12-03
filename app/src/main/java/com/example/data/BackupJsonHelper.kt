package com.example.data

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

object BackupJsonHelper {

    private val collections = listOf(
        "habits", "habitLogs", "workoutRoutines", "workoutSchedule", "workoutLogs",
        "selfCareItems", "selfCareLogs", "salahLogs", "azkarLogs", "quranProgress",
        "plannerTasks", "weekNotes", "mimiCheckIns", "mimiSettings", "mimiMemories", "mimiThreads",
        "journalEntries", "weeklyResets", "quickCaptures", "visionItems", "libraryItems",
        "moneyTransactions", "savingsGoals", "studyTopics", "studyLogs",
        "portfolioProjects", "careerMilestones", "auraItems", "auraRoadmap",
        "auraFinances", "chapters", "achievements"
    )

    suspend fun exportFromFirestore(db: FirebaseFirestore, uid: String): String {
        val root = JSONObject()
        root.put("app", "Soft & Hotter")
        root.put("version", 1)
        root.put("exportedAtEpochMs", System.currentTimeMillis())

        val userSnap = db.collection("users").document(uid).get().await()
        if (userSnap.exists()) {
            root.put("profile", mapToJson(userSnap.data.orEmpty()))
        }

        val colsObj = JSONObject()
        for (col in collections) {
            val snaps = db.collection("users").document(uid).collection(col).get().await()
            val arr = JSONArray()
            snaps.documents.forEach { doc ->
                val itemObj = mapToJson(doc.data.orEmpty())
                itemObj.put("_docId", doc.id)
                arr.put(itemObj)
            }
            colsObj.put(col, arr)
        }
        root.put("collections", colsObj)
        return root.toString(2)
    }

    suspend fun restoreToFirestore(db: FirebaseFirestore, uid: String, rawJson: String): Int {
        val root = JSONObject(rawJson)
        val colsObj = root.optJSONObject("collections") ?: return 0
        var count = 0

        if (root.has("profile")) {
            val profileMap = jsonToMap(root.getJSONObject("profile")).toMutableMap()
            profileMap["userId"] = uid
            profileMap["initialized"] = true
            profileMap.remove("createdAt")
            profileMap.remove("updatedAt")
            profileMap["updatedAt"] = FieldValue.serverTimestamp()
            val userRef = db.collection("users").document(uid)
            val existing = userRef.get().await()
            if (existing.exists()) {
                userRef.update(profileMap).await()
            } else {
                profileMap["createdAt"] = FieldValue.serverTimestamp()
                userRef.set(profileMap).await()
            }
            count++
        }

        for (col in collections) {
            val arr = colsObj.optJSONArray(col) ?: continue
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val docId = obj.optString("_docId", "").ifBlank { "restored_${System.currentTimeMillis()}_$i" }
                val map = jsonToMap(obj).toMutableMap()
                map.remove("_docId")
                map.remove("id")
                map.remove("createdAt")
                map.remove("updatedAt")
                val ref = db.collection("users").document(uid).collection(col).document(docId)
                val existing = ref.get().await()
                if (existing.exists()) {
                    map["updatedAt"] = FieldValue.serverTimestamp()
                    ref.update(map).await()
                } else {
                    map["createdAt"] = FieldValue.serverTimestamp()
                    map["updatedAt"] = FieldValue.serverTimestamp()
                    ref.set(map).await()
                }
                count++
            }
        }
        return count
    }

    private fun mapToJson(map: Map<String, Any?>): JSONObject {
        val obj = JSONObject()
        map.forEach { (k, v) ->
            when (v) {
                null -> {}
                is Timestamp -> obj.put(k, v.toDate().time)
                is Number, is Boolean, is String -> obj.put(k, v)
                is List<*> -> obj.put(k, JSONArray(v))
                is Map<*, *> -> obj.put(k, mapToJson(v.entries.associate { it.key.toString() to it.value }))
                else -> obj.put(k, v.toString())
            }
        }
        return obj
    }

    private fun jsonToMap(obj: JSONObject): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.get(key)
            if (value != JSONObject.NULL) {
                map[key] = when (value) {
                    is JSONObject -> jsonToMap(value)
                    is JSONArray -> (0 until value.length()).map { value.get(it) }
                    else -> value
                }
            }
        }
        return map
    }
}
