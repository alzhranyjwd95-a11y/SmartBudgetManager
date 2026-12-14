package com.example.smartbudgetmanager;

import android.os.Bundle;
import android.graphics.Typeface;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.util.List;
import java.util.Locale;

public class ExpenseHistoryActivity extends AppCompatActivity {
    private LinearLayout container; private DatabaseHelper databaseHelper;
    @Override protected void onCreate(Bundle savedInstanceState){
        super.onCreate(savedInstanceState);setContentView(R.layout.activity_expense_history);
        databaseHelper=new DatabaseHelper(this);container=findViewById(R.id.expenseHistoryContainer);
        findViewById(R.id.btnHistoryBack).setOnClickListener(v->finish());loadExpenses();
    }
    private void loadExpenses(){
        container.removeAllViews();List<ExpenseRecord> records=databaseHelper.getAllExpenses();
        if(records.isEmpty()){addRow("No expenses recorded yet.",false);return;}
        double total=0;
        for(ExpenseRecord e:records){total+=e.getAmount();
            String text=String.format(Locale.US,"%s  |  %.2f SAR\nDate: %s",e.getCategory(),e.getAmount(),e.getDate());
            if(e.getDescription()!=null&&!e.getDescription().trim().isEmpty())text+="\nDescription: "+e.getDescription();
            if(e.getLocation()!=null&&!e.getLocation().trim().isEmpty())text+="\nLocation: "+e.getLocation();
            addRow(text,false);
        }
        addRow(String.format(Locale.US,"Total expenses: %.2f SAR",total),true);
    }
    private void addRow(String text,boolean bold){
        TextView row=new TextView(this);row.setText(text);row.setTextSize(15);row.setTextColor(getColor(R.color.text_primary));
        row.setPadding(dp(16),dp(14),dp(16),dp(14));if(bold)row.setTypeface(null,Typeface.BOLD);
        row.setBackgroundResource(R.drawable.bg_icon_primary);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);container.addView(row,p);
    }
    private int dp(int v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
}
