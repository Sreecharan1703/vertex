package com.vertex.vertex.helper;

import com.vertex.vertex.dto.KeyValueItem;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class EnvListToMapConverter {
    public EnvListToMapConverter() {
    }

    public static Map<String, String> toEnvMap(List<KeyValueItem> envVars) {
        Map<String, String> map = new LinkedHashMap<>();
        if (envVars == null || envVars.isEmpty()) {
            return map;
        }

        for (KeyValueItem item : envVars) {
            if (item == null || item.keyname() == null) continue;
            String key = item.keyname().trim();
            if (key.isEmpty()) continue;

            String value = item.keyvalue() == null ? "" : item.keyvalue();
            map.put(key, value);
        }
        return map;
    }
}
