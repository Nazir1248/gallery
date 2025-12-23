package com.simplemobiletools.gallery.pro.views;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.Typeface;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatTextView;

import com.simplemobiletools.gallery.pro.R;


public class CustomFontTextView extends AppCompatTextView {

    public static final String ANDROID_SCHEMA = "http://schemas.android.com/apk/res/android";

    public CustomFontTextView(Context context, AttributeSet attrs) {
        super(context, attrs);

        applyCustomFont(context, attrs);
    }

    public CustomFontTextView(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);

        applyCustomFont(context, attrs);
    }

    private void applyCustomFont(Context context, AttributeSet attrs) {
        TypedArray attributeArray = context.obtainStyledAttributes(
                attrs,
                R.styleable.CustomFontTextView);

        String fontName = attributeArray.getString(R.styleable.CustomFontTextView_fontname);
        int textStyle = attrs.getAttributeIntValue(ANDROID_SCHEMA, "textStyle", Typeface.NORMAL);

        Typeface customFont = selectTypeface(context, fontName, textStyle);
        setTypeface(customFont);

        attributeArray.recycle();
    }

    private Typeface selectTypeface(Context context, String fontName, int textStyle) {
        if (fontName.contentEquals(context.getString(R.string.font_regular))) {
            return FontCache.getTypeface("fonts/Roboto-Regular.ttf", context);
        } else if (fontName.contentEquals(context.getString(R.string.font_light))) {
            return FontCache.getTypeface("fonts/Roboto-Light.ttf", context);
        } else if (fontName.contentEquals(context.getString(R.string.font_medium))) {
            return FontCache.getTypeface("fonts/Roboto-Medium.ttf", context);
        } else if (fontName.contentEquals(context.getString(R.string.font_bold))) {
            return FontCache.getTypeface("fonts/Roboto-Bold.ttf", context);
        } else {
            return FontCache.getTypeface("fonts/Roboto-Regular.ttf", context);
        }
    }

}
