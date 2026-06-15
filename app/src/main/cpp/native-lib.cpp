#include <jni.h>
#include <string>

extern "C" JNIEXPORT jstring JNICALL
Java_net_rcdevgames_billingwaw_utils_NativeCrypto_getSecretKey(
        JNIEnv* env,
        jobject /* this */) {
    
    // Obfuscated 32-byte key: "WawBillingSecretKey2026!@#$5678"
    // XORed with 0x5A
    unsigned char obf_key[] = {
        0x0D, 0x3B, 0x2D, 0x18, 0x33, 0x36, 0x36, 0x33, 0x34, 0x3D, 0x09, 0x3F, 0x39, 0x28, 0x3F, 0x2E, 
        0x11, 0x3F, 0x23, 0x18, 0x68, 0x6D, 0x68, 0x38, 0x39, 0x6E, 0x6D, 0x6D, 0x6F, 0x68, 0x69, 0x6A
    };
    
    int len = sizeof(obf_key) / sizeof(obf_key[0]);
    char* key = new char[len + 1];
    for (int i = 0; i < len; i++) {
        key[i] = (char)(obf_key[i] ^ 0x5A);
    }
    key[len] = '\0';
    
    jstring result = env->NewStringUTF(key);
    delete[] key;
    
    return result;
}

extern "C" JNIEXPORT jstring JNICALL
Java_net_rcdevgames_billingwaw_utils_NativeCrypto_getIv(
        JNIEnv* env,
        jobject /* this */) {
    // 16-byte IV for AES/CBC or AES/GCM
    // Original: "WawInitVect1234!"
    // XORed with 0x5A
    unsigned char obf_iv[] = {
        0x0D, 0x3B, 0x2D, 0x13, 0x34, 0x33, 0x2E, 0x0C, 0x3F, 0x39, 0x2E, 0x6B, 0x68, 0x69, 0x6E, 0x7B
    };
    
    int len = sizeof(obf_iv) / sizeof(obf_iv[0]);
    char* iv = new char[len + 1];
    for (int i = 0; i < len; i++) {
        iv[i] = (char)(obf_iv[i] ^ 0x5A);
    }
    iv[len] = '\0';
    
    jstring result = env->NewStringUTF(iv);
    delete[] iv;
    
    return result;
}
