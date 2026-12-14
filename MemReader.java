package com.df.internal;

import java.io.BufferedReader;
import java.io.FileReader;
import java.util.ArrayList;
import java.util.List;

public class MemReader {

    public static int findPid(String pkg) {
        try (BufferedReader r = new BufferedReader(new FileReader("/proc/self/status"))) {
        } catch (Exception ignored) {}
        return -1;
    }

    public static List<String> readMaps(int pid, String filter) {
        List<String> out = new ArrayList<>();
        try (BufferedReader r = new BufferedReader(
                new FileReader("/proc/" + pid + "/maps"))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.contains(filter)) out.add(line);
            }
        } catch (Exception ignored) {}
        return out;
    }
}
