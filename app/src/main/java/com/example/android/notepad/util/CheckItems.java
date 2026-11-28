package com.example.android.notepad.util;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * 待办清单的序列化工具：清单以 JSON 数组保存于笔记的 check_items 字段。
 */
public final class CheckItems {

    private CheckItems() {
    }

    public static final class Item {
        public String text;
        public boolean done;

        public Item() {
        }

        public Item(String text, boolean done) {
            this.text = text;
            this.done = done;
        }
    }

    public static ArrayList<Item> parse(String json) {
        ArrayList<Item> items = new ArrayList<Item>();
        if (json == null || json.trim().isEmpty()) {
            return items;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.optJSONObject(i);
                if (object == null) {
                    continue;
                }
                Item item = new Item();
                item.text = object.optString("text", "");
                item.done = object.optBoolean("done", false);
                items.add(item);
            }
        } catch (JSONException ignored) {
            // 数据损坏时按空清单处理
        }
        return items;
    }

    public static String toJson(List<Item> items) {
        JSONArray array = new JSONArray();
        if (items != null) {
            for (Item item : items) {
                JSONObject object = new JSONObject();
                try {
                    object.put("text", item.text == null ? "" : item.text);
                    object.put("done", item.done);
                } catch (JSONException ignored) {
                    // 不会发生
                }
                array.put(object);
            }
        }
        return array.toString();
    }

    public static int doneCount(List<Item> items) {
        int count = 0;
        if (items != null) {
            for (Item item : items) {
                if (item.done) {
                    count++;
                }
            }
        }
        return count;
    }

    /**
     * 生成清单的纯文本形式，用于摘要或复制到剪贴板。
     */
    public static String toPlainText(List<Item> items) {
        StringBuilder builder = new StringBuilder();
        if (items != null) {
            for (Item item : items) {
                if (item.text == null || item.text.trim().isEmpty()) {
                    continue;
                }
                builder.append(item.done ? "[x] " : "[ ] ").append(item.text.trim()).append('\n');
            }
        }
        return builder.toString().trim();
    }
}
