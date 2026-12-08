package com.eclipsesource.v8;

import com.quickjs.JSArray;
import com.quickjs.JSContext;

/**
 * J2V8 兼容层：包装 QuickJS 的 JSArray，提供 j2v8 V8Array 常用 API。
 */
public class V8Array extends V8Object {
    private final JSArray jsArray;

    public V8Array(JSArray jsArray, JSContext context) {
        super(jsArray, context);
        this.jsArray = jsArray;
    }

    public String getString(int index) {
        return jsArray.getString(index);
    }

    public int getInteger(int index) {
        return jsArray.getInteger(index);
    }

    public double getDouble(int index) {
        return jsArray.getDouble(index);
    }

    public boolean getBoolean(int index) {
        return jsArray.getBoolean(index);
    }

    public int length() {
        return jsArray.length();
    }

    public JSArray getNativeArray() {
        return jsArray;
    }
}
