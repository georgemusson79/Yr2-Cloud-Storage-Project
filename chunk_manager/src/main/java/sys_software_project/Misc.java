package sys_software_project;

import java.security.SecureRandom;
import java.util.Random;

public class Misc {
    public static String generateRandomString(int length) {
        Random random = new Random();
        StringBuilder result = new StringBuilder();

        String charSet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";

        for (int i = 0; i < length; i++) {
            int index = random.nextInt(charSet.length());
            result.append(charSet.charAt(index));
        }

        return result.toString();
    }
}
