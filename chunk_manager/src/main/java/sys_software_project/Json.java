package sys_software_project;

import java.util.HashMap;
import java.util.Map;

import com.google.gson.Gson;

public class Json {
    public static Map<String, Object> jsonToMap(String json) {
        Gson gson = new Gson();
        Map<String, Object> map = new HashMap<>();
        map = gson.fromJson(json, map.getClass());
        return map;
    }
}
