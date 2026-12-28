package com.liskovsoft.smartyoutubetv2.tv.ui.browse;

import android.content.Context;
import android.graphics.Typeface;
import android.util.SparseArray;
import android.widget.TextView;

/** Static Inter weights for TVs without variable font support. */
public final class HybridType {
    private static final SparseArray<Typeface> FACES = new SparseArray<>();

    private static Typeface face(Context context, int weight) {
        Typeface face = FACES.get(weight);
        if (face == null) {
            face = Typeface.createFromAsset(context.getAssets(), "hybrid/inter-" + weight + ".ttf");
            FACES.put(weight, face);
        }
        return face;
    }

    public static void apply(TextView view, int weight) {
        view.setTypeface(face(view.getContext(), weight));
        view.getPaint().setFakeBoldText(false);
    }
}
