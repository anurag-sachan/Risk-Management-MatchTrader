package com.algo;

import java.io.IOException;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class MatchTrader {

    static String base_url="https://mtr-competition.fundingpips.com";
    // static String base_url="https://trading.cryptofundtrader.com";

    public static void login() throws IOException {
        OkHttpClient client = new OkHttpClient();
        MediaType mediaType = MediaType.parse("application/json");
        
        // String json = "{"
        //     + "\"email\": \"demo+FTP@fundedtradingplus.com\","
        //     + "\"password\": \"FTPNewPW2023!F$\","
        //     + "\"brokerId\": \"1\""
        //     + "}";

        String email = FileHandler.readFromFile("env", "email");
        String password = FileHandler.readFromFile("env", "password");
        String brokerId = FileHandler.readFromFile("env", "brokerId");
        String tradingAccountId = FileHandler.readFromFile("env", "tradingAccountId");

        String json = "{"
            + "\"email\": \"" + email + "\","
            + "\"password\": \"" + password + "\","
            + "\"brokerId\": \"" + brokerId + "\""
            + "}";

        
        RequestBody body = RequestBody.create(mediaType, json);
        Request request = new Request.Builder()
            // .url("https://mtt.ftuk.com/mtr-core-edge/login")
            // .url("https://mtr.gooeytrade.com/mtr-core-edge/login")
            .url(base_url+"/mtr-core-edge/login")
            .post(body)
            .addHeader("Content-Type", "application/json")
            .build();

        String mainToken = "";
        String systemUuid = "";
        String tradingApiToken = "";

        try (Response response = client.newCall(request).execute()) {
            if (response.isSuccessful() && response.body() != null && response.header("Content-Type").equals("application/json")) {
                String responseBody = response.body().string();
                ObjectMapper objectMapper = new ObjectMapper();
                JsonNode rootNode = objectMapper.readTree(responseBody);
                
                mainToken = rootNode.get("token").asText();
                JsonNode tradingAccounts = rootNode.get("tradingAccounts");
                
                for (JsonNode account : tradingAccounts) {
                    // if (account.get("tradingAccountId").asText().equals("520408")) {
                    if (account.get("tradingAccountId").asText().equals(tradingAccountId)) {
                        systemUuid = account.get("offer").get("system").get("uuid").asText();
                        tradingApiToken = account.get("tradingApiToken").asText();
                        break;
                    }
                }
            }
        }

        FileHandler.writeToFile("env", "tradingApiToken",tradingApiToken);
        FileHandler.writeToFile("env", "Cookie","co-auth="+mainToken);
        FileHandler.writeToFile("env", "systemUuid",systemUuid);
    }

    public static String getOpenPositions() throws IOException, InterruptedException {
        OkHttpClient client = new OkHttpClient();
        String res="";
        boolean success=false;
        while (!success) {
            String url = base_url+"/mtr-api/" + FileHandler.readFromFile("env","systemUuid") + "/open-positions";
            
            Request request = new Request.Builder()
            .url(url)
            .addHeader("Auth-trading-api", FileHandler.readFromFile("env","tradingApiToken"))
            .addHeader("Cookie", FileHandler.readFromFile("env","Cookie"))
            .addHeader("Accept", "application/json")
            .build();
            
            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null && response.header("Content-Type").equals("application/json")) {
                    success=true;
                    res = response.body().string();
                }
                if(!success) login();
            }
        }
        return res;
    }

    // public static String openPosition(String symbol, float volume, float price, String orderSide, double SL) throws IOException {
    public static String openPosition(String symbol, float volume, String orderSide) throws IOException {
        OkHttpClient client = new OkHttpClient();
        String res="";
        boolean success=false;
        while (!success) {
        MediaType mediaType = MediaType.parse("application/json");
        String url = base_url+"/mtr-api/" + FileHandler.readFromFile("env","systemUuid") + "/position/open";

        String json = String.format(
            "{\"instrument\":\"%s\",\"volume\":%f,\"orderSide\":\"%s\",\"isMobile\":false}",
            symbol, volume, orderSide
            // "{\"instrument\":\"%s\",\"volume\":%f,\"orderSide\":\"%s\",\"slPrice\":%f,\"isMobile\":false}",
            // symbol, volume, orderSide, SL
            // "{\"instrument\":\"%s\",\"volume\":%f,\"price\":%f,\"orderSide\":\"%s\",\"slPrice\":%f,\"isMobile\":false}",
            // symbol, volume, price, orderSide, SL
        );
        
        RequestBody body = RequestBody.create(json, mediaType);
        Request request = new Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Auth-trading-api", FileHandler.readFromFile("env","tradingApiToken"))
            .addHeader("Cookie", FileHandler.readFromFile("env","Cookie"))
            .addHeader("Content-Type", "application/json")
            .build();

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null && response.header("Content-Type").equals("application/json")) {
                    ObjectMapper objectMapper = new ObjectMapper();
                    JsonNode rootNode = objectMapper.readTree(response.body().string());
                    String orderId = rootNode.get("orderId").asText();
                    success=true;
                    res = orderId;
                }
                if(response.code() == 400) return "TRADE_FAILED";
                if(!success) login();
            }
        }
        return res;
    }

    public static String closePosition(String id, String symbol, String orderSide, String volume) throws IOException, InterruptedException {
    OkHttpClient client = new OkHttpClient().newBuilder().build();
    String res = "";
    boolean success = false;
    while (!success) {
        String url = base_url + "/mtr-api/" + FileHandler.readFromFile("env","systemUuid") + "/position/close";
        MediaType mediaType = MediaType.parse("application/json");
        double vol = Double.parseDouble(volume);
        String json = String.format(
            "{\"positionId\":\"%s\",\"instrument\":\"%s\",\"orderSide\":\"%s\",\"volume\":%f,\"isMobile\":false}",
            id, symbol, orderSide, vol);
        RequestBody body = RequestBody.create(json, mediaType);
        Request request = new Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Auth-trading-api", FileHandler.readFromFile("env","tradingApiToken"))
            .addHeader("Cookie", FileHandler.readFromFile("env","Cookie"))
            .build();
        try (Response response = client.newCall(request).execute()) {
            response.body().string();  // Consume body
            if (response.isSuccessful()) {
                res = "Position closed successfully.";
                success = true;
            } else if (!success) {
                login();
            }
        }
    }
    return res;
}


    public static String editPosition(String symbol, String id, String orderSide, String volume, double slPrice, double tpPrice) throws IOException {
        double vol=Double.parseDouble(volume);
        OkHttpClient client = new OkHttpClient();
        String res="";
        boolean success=false;
        while (!success) {
        MediaType mediaType = MediaType.parse("application/json");
        String url = base_url+"/mtr-api/" + FileHandler.readFromFile("env","systemUuid") + "/position/edit";

        String json = String.format(
            "{\"instrument\":\"%s\",\"id\":\"%s\",\"orderSide\":\"%s\",\"volume\":%f,\"slPrice\":%f,\"tpPrice\":%f,\"isMobile\":false}",
                symbol, id, orderSide, vol, slPrice, tpPrice
            // "{\"instrument\":\"%s\",\"volume\":%f,\"price\":%f,\"orderSide\":\"%s\",\"slPrice\":%f,\"isMobile\":false}",
            // symbol, volume, price, orderSide, SL
        );
        
        RequestBody body = RequestBody.create(json, mediaType);
        Request request = new Request.Builder()
            .url(url)
            .post(body)
            .addHeader("Auth-trading-api", FileHandler.readFromFile("env","tradingApiToken"))
            .addHeader("Cookie", FileHandler.readFromFile("env","Cookie"))
            .addHeader("Content-Type", "application/json")
            .build();

            try (Response response = client.newCall(request).execute()) {
                if (response.isSuccessful() && response.body() != null && response.header("Content-Type").equals("application/json")) {
                    ObjectMapper objectMapper = new ObjectMapper();
                    JsonNode rootNode = objectMapper.readTree(response.body().string());
                    String orderId = rootNode.get("orderId").asText();
                    success=true;
                    res = orderId;
                }
                if(response.code() == 400) return "EDIT_FAILED";
                if(!success) login();
            }
        }
        return res;
    }
}
