package com.algo;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.Set;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public class Algo {
        static String path="/Users/anurag/Documents/crypto";
        static HttpClient client = HttpClient.newHttpClient();

        public static float LTP(String str) throws IOException, InterruptedException {
        String baseURL = "https://scanner.tradingview.com/symbol";
        String symbol = str;
        String encodedSymbol = URLEncoder.encode(symbol, StandardCharsets.UTF_8);
        String fields = "close";
        String encodedFields = URLEncoder.encode(fields, StandardCharsets.UTF_8);
        String url = baseURL + "?symbol=COINBASE:" + encodedSymbol + "&fields=" + encodedFields+ "&no_404=true";
        
        float val=0;
        boolean success=false;
        while (!success) {
            HttpRequest request = HttpRequest.newBuilder()
                    .GET()
                    .uri(URI.create(url))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(response.body());
            if(jsonNode.size()!=0){
                JsonNode dataNode = jsonNode.get(fields);
                val = Float.parseFloat(dataNode.toString());
                success=true;
            }
            if(!success) Thread.sleep(1000);
        }
        return val;
    }

    public static float CCI(String str, String time) throws IOException, InterruptedException {
        String baseURL = "https://scanner.tradingview.com/symbol";
        String symbol = str;
        String encodedSymbol = URLEncoder.encode(symbol, StandardCharsets.UTF_8);
        String fields = "CCI20"+time;
        String encodedFields = URLEncoder.encode(fields, StandardCharsets.UTF_8);
        String url = baseURL + "?symbol=COINBASE:" + encodedSymbol + "&fields=" + encodedFields+ "&no_404=true";

        float val=0;
        boolean success=false;
        while (!success) {
            HttpRequest request = HttpRequest.newBuilder()
            .GET()
            .uri(URI.create(url))
            .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            ObjectMapper objectMapper = new ObjectMapper();
            JsonNode jsonNode = objectMapper.readTree(response.body());
            if(jsonNode.size()!=0){
                JsonNode dataNode = jsonNode.get(fields);
                val = Float.parseFloat(dataNode.toString());
                success=true;
            }
            if(!success) Thread.sleep(1000);
        }
        return val;
    }

    public static void syncPositions() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(MatchTrader.getOpenPositions());
        JsonNode positions = root.get("positions");
        Map<String, String[]> existingPositions = new HashMap<>();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(path+"/src/main/java/com/algo/data/OpenPositions.csv"))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");
                existingPositions.put(parts[0], parts);
            }
        } catch (FileNotFoundException e) {
            new File(path+"/src/main/java/com/algo/data/OpenPositions.csv").createNewFile();
        }
    
        Set<String> apiPositionIds = new HashSet<>();
        List<String> newPositions = new ArrayList<>();
        List<String> updatedPositions = new ArrayList<>();
    
        for (JsonNode position : positions) {
            String id = position.get("id").asText();
            String symbol = position.get("symbol").asText();
            String volume = position.get("volume").asText();
            String side = position.get("side").asText();
            double openPrice = position.get("openPrice").asDouble();
            float stopLoss = Float.parseFloat(position.get("stopLoss").asText());

            // SL-price level
            if(stopLoss==0){
                // int sL=60, spreads=20, tP=2*(sL+spreads); for 1:2 w/ spreads
                int sL=60, spreads=20, tP=120;
                if(side.equals("SELL")) MatchTrader.editPosition(symbol, id, side, volume, 0, openPrice-tP);
                if(side.equals("BUY")) MatchTrader.editPosition(symbol, id, side, volume, 0, openPrice+tP);
                // if(side.equals("SELL")) MatchTrader.editPosition(symbol, id, side, volume, openPrice+(sL+spreads), openPrice-tP);
                // if(side.equals("BUY")) MatchTrader.editPosition(symbol, id, side, volume, openPrice-(sL+spreads), openPrice+tP);
            } 
            float slPips = calculateTradeSL(openPrice, stopLoss);

            // if(symbol.equals("EURUSD")){
            apiPositionIds.add(id);

            if (existingPositions.containsKey(id)) {
                String[] existingPosition = existingPositions.get(id);
                String existingVolume = existingPosition[3];
                float existingSlPips = stopLoss / (Float.parseFloat(existingPosition[3]) * 100000);
                
                if (!volume.equals(existingVolume) || Math.abs(slPips - existingSlPips) > 0.0001) {
                    updatedPositions.add(String.format("%s,%s,%s,%s,%.2f",
                        id, existingPosition[1], existingPosition[2], volume, 
                        slPips * Float.parseFloat(volume) * 100000));
                } else {
                    updatedPositions.add(String.join(",", existingPosition));
                }
            } else {
                System.out.println("New position found: " + id);
                System.out.printf("Exit-strategy( 2:1 ) > %s, %s, %s :\n", id, symbol, side);
                
                // Scanner sc = new Scanner(System.in);
                // long startTime = System.currentTimeMillis();
                String strategy = "";
                
                // while ((System.currentTimeMillis() - startTime) < 10000 && System.in.available() == 0) {
                //     Thread.sleep(1000);
                // }
                
                // if (System.in.available() > 0) {
                //     strategy = sc.nextLine().trim();
                // } else {
                //     strategy = "CCI1M";
                // }
                strategy = "CCI1M";
                
                newPositions.add(String.format("%s,%s,%s,%s,%.2f",
                    id, strategy, side, volume, slPips * Float.parseFloat(volume) * 100000));
            }
            // }
        }
    
        existingPositions.keySet().removeIf(id -> !apiPositionIds.contains(id));
    
        try (PrintWriter writer = new PrintWriter(new FileWriter(path+"/src/main/java/com/algo/data/OpenPositions.csv"))) {
            for (String position : updatedPositions) {
                writer.println(position);
            }
            for (String position : newPositions) {
                writer.println(position);
            }
        }
    }

    public static void competition_acc(JsonNode position) throws InterruptedException, IOException {
        String symbol = position.get("symbol").asText();
        String side = position.get("side").asText();
        double openPrice = position.get("openPrice").asDouble();
        
        int sl=60, spreads=20, tp=100;

        // btc 1lot -> 80 pips -> 100$ (basically 1lot=100$), number of lots = risk capacity/100
        // 5000/100 = 50 lots => max allowed lots 2.5 => iter 50/2.5 => iter = 25

        int riskCap=Integer.parseInt(FileHandler.readFromFile("db", "riskCap"));
        // float vol=riskCap/(sl+2*spreads);
        int risk_per_lot=sl+2*spreads; //60 sL + 20 sp + 20 sp => 100
        float max_allowed_lots=2.0f;
        int iter=(int)(riskCap/(risk_per_lot*max_allowed_lots));


        System.out.println();
        System.out.println("xxxx ---- Click -> o <- to execute HF Orders ---- xxxx");
        Scanner sc = new Scanner(System.in);
        String mode = "";
        
        long startTime = System.currentTimeMillis();
        while ((System.currentTimeMillis() - startTime) < 2000 && System.in.available() == 0) {
            Thread.sleep(2000);
        }
        
        if (System.in.available() > 0) {
            mode = sc.nextLine().trim();
        }

        if((mode.equals("o") || mode.equals("O"))){
            for(int i=0; i<iter; i++){
                if(side.equals("BUY")){
                    MatchTrader.openPosition(symbol, max_allowed_lots, "SELL");
                    MatchTrader.openPosition(symbol, max_allowed_lots, "BUY");
                }else{
                    MatchTrader.openPosition(symbol, max_allowed_lots, "BUY");
                    MatchTrader.openPosition(symbol, max_allowed_lots, "SELL");
                }
            }
            Algo.closeFakePositions(side);
            System.out.println();
        }
    }

    private static void closeFakePositions(String orderSide) throws JsonMappingException, JsonProcessingException, IOException, InterruptedException {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode root = mapper.readTree(MatchTrader.getOpenPositions());
        JsonNode positions = root.get("positions");

        for (JsonNode position : positions) {
            String id = position.get("id").asText();
            String symbol = position.get("symbol").asText();
            String volume = position.get("volume").asText();
            String side = position.get("side").asText();

            if(!side.equals(orderSide)) MatchTrader.closePosition(id, symbol, side, volume);
        }
    }

    private static float calculateTradeSL(double openPrice, double stopLoss) {
        return Math.abs((float)((openPrice - stopLoss)));
    }
}
