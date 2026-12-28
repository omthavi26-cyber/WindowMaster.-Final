package com.windowmaster.app;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.graphics.*;
import android.net.Uri;
import android.view.*;
import android.widget.*;
import java.io.InputStream;
import java.util.ArrayList;

public class MainActivity extends Activity {
    private DrawingView drawing;
    private TextView status;
    private static final int PICK_IMAGE = 10;
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(14,14,14,14);
        page.setBackgroundColor(Color.rgb(245,247,250));

        TextView title = new TextView(this);
        title.setText("Window Master");
        title.setTextSize(25); title.setTextColor(Color.rgb(25,38,58));
        title.setTypeface(null,1);
        page.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Photo + vector workspace");
        sub.setTextSize(13); sub.setTextColor(Color.DKGRAY);
        page.addView(sub);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        Button photo = new Button(this); photo.setText("Add Photo");
        photo.setOnClickListener(v -> { Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT); i.setType("image/*"); i.addCategory(Intent.CATEGORY_OPENABLE); startActivityForResult(i,PICK_IMAGE); });
        Button overlay = new Button(this); overlay.setText("Overlay");
        overlay.setOnClickListener(v -> { drawing.setMode(0); status.setText("Overlay mode: vector on photo"); });
        Button split = new Button(this); split.setText("Split");
        split.setOnClickListener(v -> { drawing.setMode(1); status.setText("Split mode: photo and vector side by side"); });
        actions.addView(photo,new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(overlay,new LinearLayout.LayoutParams(0,-2,1));
        actions.addView(split,new LinearLayout.LayoutParams(0,-2,1));
        page.addView(actions);

        drawing = new DrawingView(this);
        page.addView(drawing,new LinearLayout.LayoutParams(-1,0,1));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        Button add = new Button(this); add.setText("Add point");
        add.setOnClickListener(v -> { drawing.addPoint(); status.setText("Point added. Drag points to adjust."); });
        Button clear = new Button(this); clear.setText("Clear points");
        clear.setOnClickListener(v -> { drawing.clearPoints(); status.setText("Vector points cleared."); });
        tools.addView(add,new LinearLayout.LayoutParams(0,-2,1));
        tools.addView(clear,new LinearLayout.LayoutParams(0,-2,1));
        page.addView(tools);

        status = new TextView(this);
        status.setText("Add a photo, then tap Add point. Drag a point to edit it.");
        status.setTextColor(Color.DKGRAY); status.setTextSize(12);
        page.addView(status);
        setContentView(page);
    }
    @Override protected void onActivityResult(int req,int result,Intent data) {
        super.onActivityResult(req,result,data);
        if(req==PICK_IMAGE && result==RESULT_OK && data!=null) {
            try {
                Uri u=data.getData();
                getContentResolver().takePersistableUriPermission(u,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                InputStream in=getContentResolver().openInputStream(u);
                Bitmap bm=BitmapFactory.decodeStream(in); if(in!=null) in.close();
                drawing.setBitmap(bm); status.setText("Photo loaded. Add or move points to trace the border.");
            } catch(Exception e) { status.setText("Could not open this photo. Please choose another image."); }
        }
    }

    class DrawingView extends View {
        Bitmap photo; int mode=0;
        ArrayList<PointF> points=new ArrayList<>();
        Paint p=new Paint(3); int selected=-1;
        float lastX,lastY;
        DrawingView(Activity c){super(c); setLayerType(View.LAYER_TYPE_SOFTWARE,null); setBackgroundColor(Color.WHITE);}
        void setBitmap(Bitmap b){photo=b; invalidate();}
        void setMode(int m){mode=m; invalidate();}
        void addPoint(){float x=getWidth()*.5f, y=getHeight()*.5f; if(points.isEmpty()){points.add(new PointF(getWidth()*.25f,getHeight()*.25f));points.add(new PointF(getWidth()*.75f,getHeight()*.25f));points.add(new PointF(getWidth()*.75f,getHeight()*.75f));points.add(new PointF(getWidth()*.25f,getHeight()*.75f));}else points.add(new PointF(x,y)); invalidate();}
        void clearPoints(){points.clear();invalidate();}
        protected void onDraw(Canvas c){
            super.onDraw(c);
            c.drawColor(Color.WHITE);
            if(mode==0) {
                if(photo!=null) drawBitmapFit(c,photo,0,0,getWidth(),getHeight());
                drawVector(c,0,0,getWidth(),getHeight());
            } else {
                int half=getWidth()/2;
                if(photo!=null) drawBitmapFit(c,photo,0,0,half,getHeight());
                p.setColor(Color.LTGRAY);p.setStrokeWidth(2);c.drawLine(half,0,half,getHeight(),p);
                drawVector(c,half,0,getWidth()-half,getHeight());
                p.setColor(Color.DKGRAY);p.setTextSize(28);c.drawText("PHOTO",12,32,p);c.drawText("VECTOR",half+12,32,p);
            }
            if(photo==null){p.setColor(Color.GRAY);p.setTextSize(16);c.drawText("Add a window photo to begin",24,getHeight()/2,p);}
        }
        void drawBitmapFit(Canvas c,Bitmap b,float x,float y,float w,float h){
            float s=Math.min(w/b.getWidth(),h/b.getHeight()); float dw=b.getWidth()*s, dh=b.getHeight()*s;
            RectF dst=new RectF(x+(w-dw)/2,y+(h-dh)/2,x+(w+dw)/2,y+(h+dh)/2);
            p.setAlpha(210);c.drawBitmap(b,null,dst,p);p.setAlpha(255);
        }
        void drawVector(Canvas c,float x,float y,float w,float h){
            if(points.size()>1){p.setColor(Color.rgb(0,150,136));p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(4);Path path=new Path();path.moveTo(x+points.get(0).x*w/getWidth(),y+points.get(0).y*h/getHeight());for(int i=1;i<points.size();i++)path.lineTo(x+points.get(i).x*w/getWidth(),y+points.get(i).y*h/getHeight());if(points.size()>2)path.close();c.drawPath(path,p);}
            p.setStyle(Paint.Style.FILL);
            for(PointF pt:points){p.setColor(Color.rgb(255,152,0));c.drawCircle(x+pt.x*w/getWidth(),y+pt.y*h/getHeight(),9,p);}
        }
        public boolean onTouchEvent(android.view.MotionEvent e){
            float x=e.getX(),y=e.getY();
            if(e.getAction()==MotionEvent.ACTION_DOWN){selected=-1;float best=45;for(int i=0;i<points.size();i++){float px=points.get(i).x,py=points.get(i).y;if(mode==1)px=getWidth()/2+px/2;float d=(float)Math.hypot(px-x,py-y);if(d<best){best=d;selected=i;}}lastX=x;lastY=y;return true;}
            if(e.getAction()==MotionEvent.ACTION_MOVE && selected>=0){float dx=x-lastX,dy=y-lastY;if(mode==1)dx*=2;PointF pt=points.get(selected);pt.x=Math.max(0,Math.min(getWidth(),pt.x+dx));pt.y=Math.max(0,Math.min(getHeight(),pt.y+dy));lastX=x;lastY=y;invalidate();return true;}
            if(e.getAction()==MotionEvent.ACTION_UP){selected=-1;return true;}return true;
        }
    }
}
