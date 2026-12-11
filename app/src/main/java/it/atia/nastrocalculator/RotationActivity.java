package it.atia.nastrocalculator;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.Locale;

public class RotationActivity extends Activity {
  static final int BLACK=Color.BLACK, PANEL=Color.rgb(20,20,20), ORANGE=Color.rgb(255,100,0);
  EditText motor,reduction,diameter; TextView rpmOut,rpsOut,periodOut,tipOut; Spinner type,direction;
  RotorView rotor; SharedPreferences prefs; boolean internal;

  @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("atia_rotor",MODE_PRIVATE);setContentView(ui());watch();calculate();}
  @Override protected void onPause(){super.onPause();prefs.edit().putString("motor",s(motor)).putString("reduction",s(reduction)).putString("diameter",s(diameter)).putInt("type",type.getSelectedItemPosition()).putInt("direction",direction.getSelectedItemPosition()).apply();}

  View ui(){
    ScrollView sv=new ScrollView(this);sv.setFillViewport(true);sv.setBackgroundColor(BLACK);
    LinearLayout root=column();root.setPadding(dp(18),dp(16),dp(18),dp(28));sv.addView(root);
    Button back=button("‹  MENU PRINCIPALE",PANEL,Color.WHITE);back.setOnClickListener(v->finish());root.addView(back,new LinearLayout.LayoutParams(-1,dp(46)));
    TextView title=txt("SIMULATORE ROTAZIONE",22,Color.WHITE,true);title.setGravity(17);title.setLetterSpacing(.08f);title.setPadding(0,dp(15),0,0);root.addView(title);
    TextView sub=txt("VOLANO • ELICA • VENTOLA",11,ORANGE,true);sub.setGravity(17);sub.setLetterSpacing(.08f);sub.setPadding(0,dp(4),0,dp(12));root.addView(sub);

    rotor=new RotorView();root.addView(rotor,new LinearLayout.LayoutParams(-1,dp(300)));
    root.addView(section("TIPO DI ORGANO ROTANTE"));
    type=spinner(new String[]{"Volano","Elica a 2 pale","Ventola a 6 pale"},prefs.getInt("type",0));root.addView(type,new LinearLayout.LayoutParams(-1,dp(54)));
    root.addView(section("PARAMETRI MODIFICABILI"));
    motor=field(root,"GIRI MOTORE","rpm","1400","motor");
    reduction=field(root,"RAPPORTO DI RIDUZIONE","1 :","30","reduction");
    diameter=field(root,"DIAMETRO VOLANO / ELICA","mm","300","diameter");
    TextView dl=txt("SENSO DI ROTAZIONE",12,Color.WHITE,true);dl.setPadding(dp(2),dp(8),0,dp(6));root.addView(dl);
    direction=spinner(new String[]{"Orario","Antiorario"},prefs.getInt("direction",0));root.addView(direction,new LinearLayout.LayoutParams(-1,dp(54)));

    root.addView(section("RISULTATI LIVE"));
    LinearLayout r1=row();rpmOut=result(r1,"GIRI USCITA","rpm");rpsOut=result(r1,"ROTAZIONI","giri/s");root.addView(r1);
    LinearLayout r2=row();periodOut=result(r2,"1 GIRO OGNI","s");tipOut=result(r2,"VELOCITÀ PERIFERICA","m/s");root.addView(r2);

    LinearLayout actions=row();Button pause=button("PAUSA",ORANGE,BLACK);pause.setOnClickListener(v->{rotor.running=!rotor.running;pause.setText(rotor.running?"PAUSA":"AVVIA");rotor.last=System.nanoTime();});Button reset=button("RESET",PANEL,Color.WHITE);reset.setOnClickListener(v->confirmReset());actions.addView(pause,weight());actions.addView(reset,weight());LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(52));ap.setMargins(0,dp(14),0,0);root.addView(actions,ap);
    TextView note=txt("Il pallino arancione sul bordo permette di valutare immediatamente la velocità e il senso di rotazione.",12,Color.LTGRAY,false);note.setGravity(17);note.setPadding(dp(8),dp(14),dp(8),0);root.addView(note);
    return sv;
  }

  void watch(){TextWatcher w=new TextWatcher(){public void beforeTextChanged(CharSequence s,int a,int b,int c){}public void onTextChanged(CharSequence s,int a,int b,int c){if(!internal)calculate();}public void afterTextChanged(Editable e){}};motor.addTextChangedListener(w);reduction.addTextChangedListener(w);diameter.addTextChangedListener(w);type.setOnItemSelectedListener(new SimpleItem(){public void selected(int p){rotor.kind=p;rotor.invalidate();}});direction.setOnItemSelectedListener(new SimpleItem(){public void selected(int p){rotor.clockwise=p==0;rotor.invalidate();}});}
  void calculate(){try{double m=n(motor),red=n(reduction),d=n(diameter);if(m<=0||red<=0||d<=0)throw new Exception();double rpm=m/red,rps=rpm/60.0,period=60.0/rpm,tip=Math.PI*(d/1000.0)*rpm/60.0;rpmOut.setText(f("%.2f",rpm));rpsOut.setText(f("%.3f",rps));periodOut.setText(f("%.3f",period));tipOut.setText(f("%.3f",tip));rotor.setRpm((float)rpm);}catch(Exception e){rpmOut.setText("—");rpsOut.setText("—");periodOut.setText("—");tipOut.setText("—");rotor.setRpm(0);}}
  void confirmReset(){new AlertDialog.Builder(this).setTitle("Azzerare i parametri?").setMessage("Verranno ripristinati i valori iniziali della pagina Rotazione.").setNegativeButton("ANNULLA",null).setPositiveButton("RESET",(d,w)->{internal=true;motor.setText("1400");reduction.setText("30");diameter.setText("300");type.setSelection(0);direction.setSelection(0);internal=false;prefs.edit().clear().apply();rotor.angle=0;calculate();}).show();}

  class RotorView extends View {Paint p=new Paint(3);float rpm,angle;long last=System.nanoTime();boolean running=true,clockwise=true;int kind=0;RotorView(){super(RotationActivity.this);setBackground(box(Color.rgb(8,8,8),ORANGE,14));}
    void setRpm(float value){rpm=value;last=System.nanoTime();invalidate();}
    protected void onDraw(Canvas c){super.onDraw(c);float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.55f,R=Math.min(w,h)*.34f;long now=System.nanoTime();float dt=Math.min((now-last)/1e9f,.08f);last=now;if(running&&rpm>0)angle+=(clockwise?1:-1)*rpm*6f*dt;angle%=360;c.save();c.rotate(angle,cx,cy);p.setStrokeCap(Paint.Cap.ROUND);
      if(kind==0){p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(55,55,55));c.drawCircle(cx,cy,R,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(8));p.setColor(Color.rgb(105,105,105));c.drawCircle(cx,cy,R-dp(5),p);p.setStrokeWidth(dp(4));p.setColor(ORANGE);c.drawLine(cx,cy,cx+R-dp(12),cy,p);}
      else if(kind==1){p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(28));p.setColor(Color.rgb(95,95,95));c.drawLine(cx-R+dp(18),cy,cx+R-dp(18),cy,p);p.setStrokeWidth(dp(7));p.setColor(ORANGE);c.drawLine(cx,cy,cx+R-dp(8),cy,p);}
      else{p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(82,82,82));for(int i=0;i<6;i++){c.save();c.rotate(i*60,cx,cy);RectF blade=new RectF(cx+dp(12),cy-dp(16),cx+R-dp(8),cy+dp(16));c.drawRoundRect(blade,dp(14),dp(14),p);c.restore();}p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(5));p.setColor(ORANGE);c.drawLine(cx,cy,cx+R-dp(7),cy,p);}
      p.setStyle(Paint.Style.FILL);p.setColor(Color.rgb(150,150,150));c.drawCircle(cx,cy,dp(15),p);p.setColor(ORANGE);c.drawCircle(cx+R-dp(6),cy,dp(9),p);c.restore();p.setColor(Color.WHITE);p.setTextAlign(Paint.Align.CENTER);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(dp(14));c.drawText(rpm>0?f("%.2f rpm",rpm):"FERMO",cx,dp(27),p);postInvalidateOnAnimation();}}

  abstract class SimpleItem implements AdapterView.OnItemSelectedListener{public void onItemSelected(AdapterView<?> a,View v,int p,long id){selected(p);}public void onNothingSelected(AdapterView<?> a){}public abstract void selected(int p);}
  Spinner spinner(String[] values,int selected){Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,values){public View getView(int p,View v,android.view.ViewGroup g){TextView t=(TextView)super.getView(p,v,g);t.setTextColor(Color.WHITE);t.setTextSize(16);t.setPadding(dp(14),0,dp(12),0);t.setBackground(box(PANEL,Color.rgb(55,55,55),12));return t;}};s.setAdapter(a);s.setSelection(selected);return s;}
  EditText field(LinearLayout root,String label,String unit,String fallback,String key){LinearLayout c=row();c.setGravity(Gravity.CENTER_VERTICAL);c.setPadding(dp(14),dp(7),dp(10),dp(7));c.setBackground(box(PANEL,Color.rgb(55,55,55),12));TextView l=txt(label,12,Color.WHITE,true);l.setGravity(Gravity.CENTER_VERTICAL);c.addView(l,new LinearLayout.LayoutParams(0,dp(48),1));EditText e=new EditText(this);e.setText(prefs.getString(key,fallback));e.setSelectAllOnFocus(true);e.setSingleLine();e.setGravity(Gravity.END|Gravity.CENTER_VERTICAL);e.setTextColor(Color.WHITE);e.setTextSize(19);e.setBackgroundColor(Color.TRANSPARENT);e.setInputType(2|8192);c.addView(e,new LinearLayout.LayoutParams(dp(92),dp(48)));TextView u=txt(unit,11,ORANGE,true);u.setGravity(17);c.addView(u,new LinearLayout.LayoutParams(dp(62),dp(48)));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(64));p.setMargins(0,0,0,dp(8));root.addView(c,p);return e;}
  TextView result(LinearLayout row,String label,String unit){LinearLayout b=column();b.setGravity(17);b.setPadding(dp(5),dp(8),dp(5),dp(7));b.setBackground(box(PANEL,ORANGE,12));TextView l=txt(label,10,ORANGE,true);l.setGravity(17);b.addView(l);TextView v=txt("—",18,Color.WHITE,true);v.setGravity(17);b.addView(v,new LinearLayout.LayoutParams(-1,dp(35)));TextView u=txt(unit,10,Color.LTGRAY,false);u.setGravity(17);b.addView(u);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(96),1);p.setMargins(dp(4),dp(4),dp(4),dp(4));row.addView(b,p);return v;}
  Button button(String text,int bg,int fg){Button b=new Button(this);b.setText(text);b.setTextColor(fg);b.setTextSize(12);b.setTypeface(Typeface.DEFAULT,1);b.setBackground(box(bg,ORANGE,12));return b;}LinearLayout.LayoutParams weight(){LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);p.setMargins(dp(4),0,dp(4),0);return p;}
  TextView section(String s){TextView t=txt(s,12,ORANGE,true);t.setLetterSpacing(.08f);t.setPadding(dp(2),dp(14),0,dp(9));return t;}LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);return l;}GradientDrawable box(int fill,int stroke,int radius){GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));g.setStroke(dp(1),stroke);return g;}TextView txt(String s,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,1);return t;}double n(EditText e){return Double.parseDouble(s(e).trim().replace(',','.'));}String s(EditText e){return e.getText().toString();}String f(String x,Object...v){return String.format(Locale.ITALY,x,v);}int dp(int v){return Math.round(v*getResources().getDisplayMetrics().density);}
}
