package com.example.demo.util;

import cn.hutool.core.io.FileUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ChainTxLogUtil {
    private static final String LOG_FILE = "chain_tx_runtime.log";

    private ChainTxLogUtil() {}

    public static synchronized void append(
            String contractName,
            String method,
            String user,
            String responseBody
    ) {
        try {
            JSONObject line = JSONUtil.createObj();
            line.set("ts", System.currentTimeMillis());
            line.set("contract", contractName);
            line.set("method", method);
            line.set("user", user);
            line.set("success", HttpUtil.isSuccessResponse(responseBody));
            line.set("txHash", extractText(responseBody, "transactionHash"));
            line.set("errorMessage", extractError(responseBody));
            line.set("raw", responseBody);
            FileUtil.appendUtf8String(JSONUtil.toJsonStr(line) + System.lineSeparator(), new File(LOG_FILE));
        } catch (Exception ignored) {
        }
    }

    public static JSONObject buildTodaySummary() {
        List<JSONObject> logs = readAllLogs();
        LocalDate today = LocalDate.now();
        long todayStart = today.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
        long tomorrowStart = today.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();

        int total = 0;
        int success = 0;
        int failed = 0;
        String latestFail = "-";
        JSONArray txList = JSONUtil.createArray();

        logs.sort(Comparator.comparingLong(o -> o.getLong("ts", 0L)));
        for (JSONObject item : logs) {
            long ts = item.getLong("ts", 0L);
            if (ts < todayStart || ts >= tomorrowStart) {
                continue;
            }
            total++;
            boolean ok = item.getBool("success", false);
            if (ok) success++;
            else {
                failed++;
                latestFail = item.getStr("errorMessage", latestFail);
            }
        }

        List<JSONObject> latest = new ArrayList<>(logs);
        latest.sort((a, b) -> Long.compare(b.getLong("ts", 0L), a.getLong("ts", 0L)));
        int limit = Math.min(20, latest.size());
        for (int i = 0; i < limit; i++) {
            JSONObject item = latest.get(i);
            String txHash = item.getStr("txHash", "");
            if (txHash == null || txHash.trim().isEmpty()) continue;
            JSONObject one = JSONUtil.createObj();
            one.set("ts", item.getLong("ts", 0L));
            one.set("contract", item.getStr("contract", ""));
            one.set("method", item.getStr("method", ""));
            one.set("txHash", txHash);
            one.set("success", item.getBool("success", false));
            txList.add(one);
        }

        JSONObject obj = JSONUtil.createObj();
        obj.set("todayTotal", total);
        obj.set("todaySuccess", success);
        obj.set("todayFailed", failed);
        obj.set("todaySuccessRate", total == 0 ? 0 : Math.round(success * 10000.0 / total) / 100.0);
        obj.set("latestFailReason", latestFail);
        obj.set("latestTxList", txList);
        return obj;
    }

    private static List<JSONObject> readAllLogs() {
        List<JSONObject> list = new ArrayList<>();
        try {
            File file = new File(LOG_FILE);
            if (!file.exists()) return list;
            List<String> lines = FileUtil.readLines(file, StandardCharsets.UTF_8);
            for (String line : lines) {
                if (line == null || line.trim().isEmpty()) continue;
                try {
                    list.add(JSONUtil.parseObj(line));
                } catch (Exception ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return list;
    }

    private static String extractText(String responseBody, String key) {
        try {
            JSONObject obj = JSONUtil.parseObj(responseBody);
            Object v = obj.get(key);
            return v == null ? "" : String.valueOf(v);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static String extractError(String responseBody) {
        if (responseBody == null || responseBody.trim().isEmpty()) return "-";
        try {
            JSONObject obj = JSONUtil.parseObj(responseBody);
            String msg = obj.getStr("errorMessage");
            if (msg != null && !msg.trim().isEmpty()) return msg;
            msg = obj.getStr("message");
            if (msg != null && !msg.trim().isEmpty()) return msg;
            msg = obj.getStr("statusMsg");
            if (msg != null && !msg.trim().isEmpty()) return msg;
            return "-";
        } catch (Exception ignored) {
            return "-";
        }
    }
}

