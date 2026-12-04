package com.example.demo.util;

import org.fisco.bcos.sdk.crypto.hash.Keccak256;
import org.fisco.bcos.sdk.utils.Hex;

public class Byte32Util {
    //string转换byte32
    public static byte[] stringToByte32(String str) {
        return Hex.decode(str.getBytes());
    }

    //byte32转换进行keccak32
    public static byte[] byte32ToKeccak32(byte[] byte32) {
        Keccak256 keccak256 = new Keccak256();
        return keccak256.hash(byte32);
    }

    //string转换keccak32
    public static byte[] stringToKeccak32(String str) {
        return byte32ToKeccak32(stringToByte32(str));
    }
}
