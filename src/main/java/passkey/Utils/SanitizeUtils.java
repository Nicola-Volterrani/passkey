package passkey.Utils;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

public class SanitizeUtils {

    private SanitizeUtils() {}

    public static void sanitizeObject(Object obj) {
        if (obj == null) return;

        Class<?> clazz = obj.getClass();
        while (clazz != null && clazz != Object.class) {
            for (Field field : clazz.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())
                        || Modifier.isFinal(field.getModifiers())) {
                    continue;
                }

                if (!String.class.equals(field.getType())) {
                    continue;
                }

                if ("password".equalsIgnoreCase(field.getName())) {
                    continue;
                }

                field.setAccessible(true);

                try {
                    String value = (String) field.get(obj);
                    if (value == null) continue;
                    field.set(obj, sanitizeText(value));
                } catch (IllegalAccessException e) {
                    throw new RuntimeException("Failed to sanitize field: " + field.getName(), e);
                }
            }
            clazz = clazz.getSuperclass();
        }
    }

    public static String sanitizeText(String input) {
        if (input == null) return null;

        return input
                .replace("<", "")
                .replace(">", "")
                .replace("&", "")
                .replace("\"", "")
                .replace("'", "")
                .replaceAll("[\\p{Cntrl}&&[^\n\t]]", "")
                .trim();
    }
}
