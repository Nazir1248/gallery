package com.simplemobiletools.gallery.pro.Util;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;

import com.simplemobiletools.gallery.pro.R;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CountryLocator {
    private Context context;

    public CountryLocator(Context context) {
        this.context = context;
    }

    public String getCountryFromLatLon(double latitude, double longitude) {
        try {
//            AssetManager assetManager = context.getAssets();
//            InputStream inputStream = assetManager.open("cities15000.txt");

            InputStream inputStream = context.getResources().openRawResource(R.raw.cities15000);

            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

            List<Double> distanceList = new ArrayList<>();
            List<String> codeList = new ArrayList<>();
            String line;
            while ((line = reader.readLine()) != null) {
                String[] countryData = line.split("\t");
                String countryCode = countryData[8];
                double lat = Double.parseDouble(countryData[4]);
                double lon = Double.parseDouble(countryData[5]);

                double distance = distance(latitude,longitude,lat,lon);
                distanceList.add(distance);
                codeList.add(countryCode);
            }
            reader.close();

            double min = Collections.min(distanceList);
            int index = distanceList.indexOf(min);
            return getCountryFromCode(codeList.get(index));

        } catch (IOException e) {
            e.printStackTrace();
        }

        return "";
    }

    public String getCountryFromCode(String code) {
        try {

            InputStream inputStream = context.getResources().openRawResource(R.raw.country_info);

            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));

            String line;
            while ((line = reader.readLine()) != null) {
                String[] countryData = line.split("\t");
                String countryCode = countryData[0];
                String countryName = countryData[4];

                if(countryCode.equals(code)){
                    Log.e("Country Name :", countryName);
                    return countryName;
                }
            }

            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        return "";
    }

    private double distance(double lat1, double lon1, double lat2, double lon2) {
        // haversine great circle distance approximation, returns meters
        double theta = lon1 - lon2;
        double dist = Math.sin(deg2rad(lat1)) * Math.sin(deg2rad(lat2))
                + Math.cos(deg2rad(lat1)) * Math.cos(deg2rad(lat2))
                * Math.cos(deg2rad(theta));
        dist = Math.acos(dist);
        dist = rad2deg(dist);
        dist = dist * 60; // 60 nautical miles per degree of seperation
        dist = dist * 1852; // 1852 meters per nautical mile
        return (dist);
    }

    private double deg2rad(double deg) {
        return (deg * Math.PI / 180.0);
    }

    private double rad2deg(double rad) {
        return (rad * 180.0 / Math.PI);
    }
}
