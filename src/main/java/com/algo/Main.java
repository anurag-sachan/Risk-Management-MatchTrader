package com.algo;
import java.io.IOException;
import java.util.Date;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Scanner;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Main {
    public static void main(String[] args) throws Exception {
        while (true) {
            Date date=new Date();
            System.out.printf("-------------- %s --------------\n",date);
            try{
                algo();
            }catch(Exception e){
                System.err.println(e);
                System.out.println("Error running iceberg. Retrying!");
                Thread.sleep(2000);
            }
        }
    }

    static int sleepTimer=20000;
    public static void algo() throws Exception{
        strategy();
        Thread.sleep(sleepTimer);
    }

    public static void strategy() throws Exception{
        // for competition accounts
        competitiveCheck();

        Algo.syncPositions();
        HashSet<String> set=new HashSet<>();
        String[] pairs={"BTCUSDT"};
        for(String pair : pairs){
            float cci1m= Algo.CCI(pair, "|1");
            float LTP= Algo.LTP(pair);
            System.out.printf("\n%s: %s\nCCI 1M: %s", pair, LTP, cci1m);

            // tradeLots

            Date time=new Date();
            String timeStr=time.toString();
            timeStr=timeStr.split(" ")[1]+timeStr.split(" ")[2]+" "+timeStr.split(" ")[3];

            updateTrend(cci1m);

            // enum Trend{
            // UP, DOWN, OUT_OF_RANGE;
            // }

            // Trend trend = Trend.OUT_OF_RANGE;
            if(cci1m <= 100 && cci1m >= -100){
                // if(FileHandler.readFromFile("db","BU1M").equals("010")) trend=Trend.UP;
                if(FileHandler.readFromFile("db","BU1M").equals("010")) set.add(pair+": 🟢");
                // else if(FileHandler.readFromFile("db","BU1M").equals("020")) trend=Trend.DOWN;
                else if(FileHandler.readFromFile("db","BU1M").equals("020")) set.add(pair+": 🔴");
            }

            System.out.println();
            Iterator<String> setVals = set.iterator();
            String str="";
            while (setVals.hasNext()) { 
                str=str.concat(setVals.next()+" ");
            }
            System.out.println(str);
            System.out.println(" ------------------------------------------ ");
        }
    }

    private static void competitiveCheck() throws JsonMappingException, JsonProcessingException, IOException, InterruptedException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(MatchTrader.getOpenPositions());
        JsonNode positions = root.get("positions");

        if(MatchTrader.base_url.equals("https://mtr-competition.fundingpips.com") && positions.size()==1){
            Algo.competition_acc(positions.get(0));
            sleepTimer=1000;
        }
        else{
            Scanner sc = new Scanner(System.in);
            int riskCap=Integer.parseInt(FileHandler.readFromFile("db", "riskCap"));
            System.out.print("Enter Risk Capital (USD): ");
            long startTime = System.currentTimeMillis();
            while ((System.currentTimeMillis() - startTime) < 10000 && System.in.available() == 0) {
                Thread.sleep(2000);
            }
            
            if (System.in.available() > 0) {
                riskCap=sc.nextInt();
                FileHandler.writeToFile("db", "riskCap", String.valueOf(riskCap));
            }
            System.out.println(FileHandler.readFromFile("db", "riskCap"));
        }
    }

    public static void updateTrend(float CCI1M) throws IOException{
        if (CCI1M <= 100 && CCI1M >= -100) {
            FileHandler.writeToFile("db","CCI1M", String.valueOf(0.0));

            if (!FileHandler.readFromFile("db","BU1M").split("")[2].equals("0")) {
                FileHandler.writeToFile("db","BU1M", FileHandler.readFromFile("db","BU1M").concat("0").substring(1, 4));   
            }
        }
        else if (CCI1M > 100 || CCI1M < -100) {
            if (!FileHandler.readFromFile("db","BU1M").split("")[2].equals("0")) {
                ;
            } else if (CCI1M < -100) {
                if(CCI1M < Double.parseDouble(FileHandler.readFromFile("db","CCI1M"))) FileHandler.writeToFile("db","CCI1M", String.valueOf(CCI1M));
                if (!FileHandler.readFromFile("db","BU1M").split("")[2].equals("1")) FileHandler.writeToFile("db","BU1M", FileHandler.readFromFile("db","BU1M").concat("1").substring(1, 4));
            } else {
                if (CCI1M > Double.parseDouble(FileHandler.readFromFile("db","CCI1M"))) FileHandler.writeToFile("db","CCI1M", String.valueOf(CCI1M));
                if (!FileHandler.readFromFile("db","BU1M").split("")[2].equals("2")) FileHandler.writeToFile("db","BU1M", FileHandler.readFromFile("db","BU1M").concat("2").substring(1, 4));
            }
        }
    }
}
