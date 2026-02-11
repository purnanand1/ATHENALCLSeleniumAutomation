package com.maersk.lcl.utils;

public class LCLConstants {

    // Output & generated files
    public static final String OUTPUT_DIR = "C:\\Users\\PTH174\\Downloads\\LCL_Out\\";

    public static final String GENERATED_OCEAN_FILE = OUTPUT_DIR + "combined_ocean.xlsx";
    public static final String GENERATED_ORIGIN_FILE = OUTPUT_DIR + "combined_origin.xlsx";
    public static final String GENERATED_DEST_FILE   = OUTPUT_DIR + "combined_destination.xlsx";

    public static final String GENERATED_OCEAN_SHEET  = "Ocean_Combined";
    public static final String GENERATED_ORIGIN_SHEET = "Origin_Combined";
    public static final String GENERATED_DEST_SHEET   = "Destination_Combined";

    // Reference
    public static final String REFERENCE_FILE        =  "C:\\Users\\PTH174\\Downloads\\LCL Contract SRT 3.0_LCLUATMany - T1.xlsx";
   // public static final String REFERENCE_FILE        = "C:\\Users\\PTH174\\Downloads\\STAFSJO VALVES AB 2026 H1 SRT.xlsx";
    public static final String REF_SHEET_OCEAN       = "Freight";
    public static final String REF_SHEET_ORIGIN      = "Origin";
    public static final String REF_SHEET_DESTINATION = "Destination"; // if your sheet is 'destination' (lowercase), change here

    // App URL
    public static final String APP_URL = "https://pricing-preprod.maersk.com/lcl";

    private LCLConstants() {}
}
