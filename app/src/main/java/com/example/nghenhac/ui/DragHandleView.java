package com.example.nghenhac.ui;

import android.content.Context;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.ViewConfiguration;
import androidx.appcompat.widget.AppCompatImageButton;

/** Reordering by touch; keyboard and accessibility clicks retain the item actions. */
public final class DragHandleView extends AppCompatImageButton {
    private Runnable dragStart;
    private float downX,downY;
    private boolean moved;
    private final int slop;
    public DragHandleView(Context context,AttributeSet attrs){
        super(context,attrs);slop=ViewConfiguration.get(context).getScaledTouchSlop();
    }
    public void setOnDragStart(Runnable action){dragStart=action;}
    @Override public boolean onTouchEvent(MotionEvent event){
        if(!isEnabled())return false;
        switch(event.getActionMasked()){
            case MotionEvent.ACTION_DOWN:
                downX=event.getX();downY=event.getY();moved=false;setPressed(true);
                if(dragStart!=null)dragStart.run();
                return true;
            case MotionEvent.ACTION_MOVE:
                moved|=Math.abs(event.getX()-downX)>slop || Math.abs(event.getY()-downY)>slop;
                return true;
            case MotionEvent.ACTION_UP:
                setPressed(false);if(!moved)performClick();return true;
            case MotionEvent.ACTION_CANCEL:
                setPressed(false);return true;
            default:return super.onTouchEvent(event);
        }
    }
    @Override public boolean performClick(){return super.performClick();}
}
