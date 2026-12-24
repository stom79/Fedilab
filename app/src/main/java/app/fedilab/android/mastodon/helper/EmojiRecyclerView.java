package app.fedilab.android.mastodon.helper;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

public class EmojiRecyclerView extends RecyclerView {

    public EmojiRecyclerView(@NonNull Context context) {
        super(context);
        init();
    }

    public EmojiRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public EmojiRecyclerView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        EmojiAnimationLifecycle.attach(this);
    }

    @Override
    public boolean dispatchNestedPreScroll(int dx, int dy, int[] consumed, int[] offsetInWindow, int type) {
        boolean dispatched = super.dispatchNestedPreScroll(dx, dy, consumed, offsetInWindow, type);
        if (dispatched && offsetInWindow != null && getParent() instanceof View && ((View) getParent()).getRotation() == 180) {
            offsetInWindow[0] = -offsetInWindow[0];
            offsetInWindow[1] = -offsetInWindow[1];
        }
        return dispatched;
    }
}
