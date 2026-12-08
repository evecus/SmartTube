package com.eclipsesource.v8;

/**
 * J2V8 兼容层：带返回值的 Java→JS 回调。
 */
public interface JavaCallback {
    Object invoke(V8Object receiver, V8Array parameters);
}
