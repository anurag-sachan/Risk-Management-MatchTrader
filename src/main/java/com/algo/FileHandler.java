package com.algo;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;

public class FileHandler {
    static String path="/Users/anurag/Documents/crypto";
    public static String readFromFile(String filename, String str) throws IOException {
        String file=path+"/src/main/java/com/algo/data/database.txt";
        if(filename=="env") file=path+"/.env";
        BufferedReader br=new BufferedReader(new FileReader(file));
        String line;
        while ((line=br.readLine())!=null){
            String key=line.split(":")[0];
            String val;
            if(line.split(":").length>1) {
                if (key.equals("contract") || key.equals("buyTime") || key.equals("targetIndex")) val = line.split(":")[1].concat(":").concat(line.split(":")[2]);
                else val=line.split(":")[1];
            }
            else val="0";
            if(key.equals(str)) return val;
        }
        br.close();
        return "FAILED TO READ "+filename;
    }

    public static void writeToFile(String filename, String str, String newValue) throws IOException {
        String file=path+"/src/main/java/com/algo/data/database.txt";
        if(filename=="env") file=path+"/.env";
        
        File tempFile = new File(file + ".temp");

        try (BufferedReader br = new BufferedReader(new FileReader(file));
            BufferedWriter bw = new BufferedWriter(new FileWriter(tempFile))) {
            String line;

            while ((line = br.readLine()) != null) {
                String[] parts = line.split(":");
                if (parts.length >= 2) {
                    String key = parts[0].trim();
                    String value="";
                    if(parts.length==2) value = parts[1].trim();
                    else value = parts[1].trim()+":"+parts[2].trim();

                    if (key.equals(str)) {
                        bw.write(key + ":" + newValue);
                    } else {
                        bw.write(key + ":" + value);
                    }

                    bw.newLine();
                } else {
                    bw.write(line);
                    bw.newLine();
                }
            }
        }

        if (tempFile.renameTo(new File(file))) {
            ;
        } else {
            System.out.println("FAILED TO UPDATE "+filename);
        }
    }
}
