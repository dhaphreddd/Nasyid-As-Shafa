package com.example.nasyidasshafa.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.OverScroller;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.example.nasyidasshafa.R;

import java.util.ArrayList;
import java.util.List;

public class ContinuousPdfView extends ViewGroup {

    public interface OnPageChangeListener {
        void onPageChanged(int currentPage, int totalPages);
    }

    public interface OnTapListener {
        void onTap();
    }

    private final List<String> imageUrls = new ArrayList<>();
    private int pageCount = 0;
    private int currentPage = 0;

    private float scale = 1.0f;
    private float transX = 0f;
    private float scrollY = 0f;

    private ScaleGestureDetector scaleDetector;
    private GestureDetector gestureDetector;
    private OverScroller scroller;

    private OnPageChangeListener pageChangeListener;
    private OnTapListener tapListener;

    public ContinuousPdfView(@NonNull Context context) {
        super(context);
        init(context);
    }

    public ContinuousPdfView(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }

    public ContinuousPdfView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }

    private void init(Context context) {
        // Izinkan child views (halaman 2 dst) digambar di luar koordinat awal viewport saat di-scroll
        setClipChildren(false);
        setClipToPadding(false);

        scroller = new OverScroller(context);

        scaleDetector = new ScaleGestureDetector(context, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScaleBegin(ScaleGestureDetector detector) {
                scroller.forceFinished(true);
                return true;
            }

            @Override
            public boolean onScale(ScaleGestureDetector detector) {
                float prevScale = scale;
                scale *= detector.getScaleFactor();
                scale = Math.max(1.0f, Math.min(scale, 4.0f));

                float focusY = detector.getFocusY();
                scrollY = (scrollY + focusY) * (scale / prevScale) - focusY;

                clampOffsets();
                invalidate();
                return true;
            }

            @Override
            public void onScaleEnd(ScaleGestureDetector detector) {
                clampOffsets();
                invalidate();
            }
        });

        gestureDetector = new GestureDetector(context, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent e) {
                scroller.forceFinished(true);
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, MotionEvent e2, float distanceX, float distanceY) {
                if (scaleDetector.isInProgress()) return false;
                if (scale > 1.0f) {
                    transX -= distanceX;
                }
                scrollY += distanceY;
                clampOffsets();
                invalidate();
                return true;
            }

            @Override
            public boolean onFling(MotionEvent e1, MotionEvent e2, float velocityX, float velocityY) {
                if (scaleDetector.isInProgress()) return false;
                scroller.forceFinished(true);
                scroller.fling(
                        (int) transX, (int) scrollY,
                        (scale > 1.0f) ? (int) velocityX : 0, (int) -velocityY,
                        (int) -getMaxTransX(), (int) getMaxTransX(),
                        0, getMaxScrollY()
                );
                postInvalidateOnAnimation();
                return true;
            }

            @Override
            public boolean onDoubleTap(MotionEvent e) {
                if (scale > 1.05f) {
                    animateZoom(1.0f, 0f, e.getY());
                } else {
                    animateZoom(2.2f, (getWidth() / 2f - e.getX()) * 1.2f, e.getY());
                }
                return true;
            }

            @Override
            public boolean onSingleTapConfirmed(MotionEvent e) {
                if (tapListener != null) {
                    tapListener.onTap();
                    return true;
                }
                return false;
            }
        });
    }

    public void setImages(List<String> urls) {
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (child instanceof ImageView) {
                Glide.with(getContext()).clear(child);
            }
        }
        removeAllViews();
        imageUrls.clear();
        if (urls != null) {
            imageUrls.addAll(urls);
        }
        pageCount = imageUrls.size();
        currentPage = 0;

        Context context = getContext();
        for (String url : imageUrls) {
            ImageView imageView = new ImageView(context);
            imageView.setScaleType(ImageView.ScaleType.FIT_CENTER);
            addView(imageView);

            Glide.with(context)
                    .load(url)
                    .thumbnail(0.15f)
                    .diskCacheStrategy(DiskCacheStrategy.ALL)
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .into(imageView);
        }

        resetZoom();
        requestLayout();
        invalidate();
    }

    public void setOnPageChangeListener(OnPageChangeListener listener) {
        this.pageChangeListener = listener;
    }

    public void setOnTapListener(OnTapListener listener) {
        this.tapListener = listener;
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public boolean isZoomed() {
        return scale > 1.05f;
    }

    public void resetZoom() {
        animateZoom(1.0f, 0f, getHeight() / 2f);
    }

    public void zoomTo(float targetScale) {
        animateZoom(targetScale, 0f, getHeight() / 2f);
    }

    public void animateZoom(float targetScale, float targetTransX, float focusY) {
        scroller.forceFinished(true);
        float startScale = scale;
        float startScrollY = scrollY;
        float startTransX = transX;

        float targetScrollY;
        if (targetScale <= 1.05f) {
            targetScale = 1.0f;
            targetTransX = 0f;
            targetScrollY = (startScale > 1.0f) ? (scrollY + focusY) * (1.0f / startScale) - focusY : scrollY;
        } else {
            targetScrollY = (scrollY + focusY) * (targetScale / startScale) - focusY;
        }

        float finalTargetScale = targetScale;
        float finalTargetTransX = targetTransX;
        float finalTargetScrollY = targetScrollY;

        ValueAnimator animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(220);
        animator.setInterpolator(new DecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            float fraction = (float) animation.getAnimatedValue();
            scale = startScale + (finalTargetScale - startScale) * fraction;
            transX = startTransX + (finalTargetTransX - startTransX) * fraction;
            scrollY = startScrollY + (finalTargetScrollY - startScrollY) * fraction;
            clampOffsets();
            invalidate();
        });
        animator.start();
    }

    private float getMaxTransX() {
        return (scale > 1.0f) ? (scale - 1.0f) * getWidth() / 2f : 0f;
    }

    private int getMaxScrollY() {
        int h = getHeight();
        return Math.max(0, (int) (pageCount * h * scale - h));
    }

    private void clampOffsets() {
        float maxTransX = getMaxTransX();
        transX = Math.max(-maxTransX, Math.min(transX, maxTransX));

        int maxScrollY = getMaxScrollY();
        scrollY = Math.max(0, Math.min(scrollY, maxScrollY));

        checkPageChange();
    }

    private void checkPageChange() {
        int h = getHeight();
        if (h <= 0 || pageCount <= 0) return;
        float pageHeight = h * scale;
        int page = (int) ((scrollY + h / 2f) / pageHeight);
        page = Math.max(0, Math.min(page, pageCount - 1));
        if (page != currentPage) {
            currentPage = page;
            if (pageChangeListener != null) {
                pageChangeListener.onPageChanged(currentPage, pageCount);
            }
        }
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        return true;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (pageCount == 0) return super.onTouchEvent(event);

        boolean scaleHandled = scaleDetector.onTouchEvent(event);
        boolean gestureHandled = gestureDetector.onTouchEvent(event);

        if (event.getAction() == MotionEvent.ACTION_UP || event.getAction() == MotionEvent.ACTION_CANCEL) {
            if (!scaleDetector.isInProgress()) {
                clampOffsets();
                invalidate();
            }
        }
        return scaleHandled || gestureHandled || super.onTouchEvent(event);
    }

    @Override
    public void computeScroll() {
        super.computeScroll();
        if (scroller.computeScrollOffset()) {
            if (scale > 1.0f) {
                transX = scroller.getCurrX();
            }
            scrollY = scroller.getCurrY();
            clampOffsets();
            invalidate();
            postInvalidateOnAnimation();
        }
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int width = MeasureSpec.getSize(widthMeasureSpec);
        int height = MeasureSpec.getSize(heightMeasureSpec);
        setMeasuredDimension(width, height);

        int childWidthSpec = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY);
        int childHeightSpec = MeasureSpec.makeMeasureSpec(height, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(childWidthSpec, childHeightSpec);
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int width = r - l;
        int height = b - t;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            int top = i * height;
            child.layout(0, top, width, top + height);
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        if (oldh > 0 && h > 0) {
            scrollY = scrollY * ((float) h / oldh);
            transX = transX * ((float) w / oldw);
        }
        clampOffsets();
    }

    @Override
    protected void dispatchDraw(Canvas canvas) {
        canvas.save();
        canvas.clipRect(0, 0, getWidth(), getHeight());
        canvas.translate(getWidth() / 2f + transX, -scrollY);
        canvas.scale(scale, scale);
        canvas.translate(-getWidth() / 2f, 0);

        super.dispatchDraw(canvas);
        canvas.restore();
    }

    @Override
    protected LayoutParams generateDefaultLayoutParams() {
        return new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT);
    }
}
