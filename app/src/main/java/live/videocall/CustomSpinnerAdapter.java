package live.videocall;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.res.ResourcesCompat;
import live.videocall.chat.R;

public class CustomSpinnerAdapter extends ArrayAdapter<String> {
    private Context context;
    private String[] options;
    private Typeface customFont;

    public CustomSpinnerAdapter(Context context, int textViewResourceId, String[] options) {
        super(context, textViewResourceId, options);
        this.context = context;
        this.options = options;
        this.customFont = ResourcesCompat.getFont(context, R.font.exo_2);
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        return getCustomView(position, convertView, parent);
    }

    @Override
    public View getDropDownView(int position, View convertView, ViewGroup parent) {
        return getCustomView(position, convertView, parent);
    }

    private View getCustomView(int position, View convertView, ViewGroup parent) {
        LayoutInflater inflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        View row = inflater.inflate(android.R.layout.simple_spinner_item, parent, false);

        TextView label = (TextView) row.findViewById(android.R.id.text1);
        label.setPadding(16, 32, 16, 32);
        label.setTypeface(customFont);
        label.setText(options[position]);
        label.setTextColor(Color.WHITE);

        return row;
    }
}
