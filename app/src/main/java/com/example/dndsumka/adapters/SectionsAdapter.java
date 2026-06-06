package com.example.dndsumka.adapters;

import android.content.Context;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.res.ResourcesCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dndsumka.R;

import java.util.List;

/**
 * Адаптер для отображения списка разделов справочника в боковом меню.
 * Поддерживает два режима: развёрнутый (с текстом) и свёрнутый (только иконка).
 */
public class SectionsAdapter extends RecyclerView.Adapter<SectionsAdapter.ViewHolder> {

    // =========================== КОНСТАНТЫ ОТСТУПОВ ===========================
    private static final int PADDING_TOP_BOTTOM_DP = 30;
    private static final int PADDING_SIDES_COLLAPSED_DP = 16;

    private static final float TEXT_SIZE_SP = 18;

    // =========================== ПОЛЯ ===========================
    private final List<String> sections;
    private final OnItemClickListener listener;
    private boolean isMenuExpanded = true;

    // =========================== ИНТЕРФЕЙС ===========================
    /**
     * Слушатель кликов по элементам списка.
     */
    public interface OnItemClickListener {
        /**
         * Вызывается при клике на раздел.
         * @param section название раздела
         */
        void onItemClick(String section);
    }

    // =========================== КОНСТРУКТОР ===========================
    public SectionsAdapter(List<String> sections, OnItemClickListener listener) {
        this.sections = sections;
        this.listener = listener;
    }

    // =========================== МЕТОДЫ ADAPTER ===========================
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        TextView textView = new TextView(parent.getContext());
        textView.setPadding(50, 30, 16, 30);
        textView.setTextSize(TEXT_SIZE_SP);
        Typeface typeface = ResourcesCompat.getFont(parent.getContext(), R.font.cormorant_wght);
        if (typeface != null) {
            textView.setTypeface(typeface);
        }
        return new ViewHolder(textView);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        String section = sections.get(position);
        Context context = holder.itemView.getContext();

        if (isMenuExpanded) {
            holder.textView.setText(section);
            holder.textView.setPadding(50, 30, 16, 30);
            holder.textView.setTextSize(TEXT_SIZE_SP);
            holder.textView.setTextColor(context.getColor(R.color.white));
            holder.textView.setGravity(Gravity.START);
            holder.textView.setEnabled(true);
            holder.textView.setOnClickListener(v -> listener.onItemClick(section));
        } else {
            // Свёрнутое меню: текст скрыт, отступы минимальны, клик отключён
            holder.textView.setText("");
            holder.textView.setPadding(
                    dpToPx(context, PADDING_SIDES_COLLAPSED_DP),
                    dpToPx(context, PADDING_TOP_BOTTOM_DP),
                    dpToPx(context, PADDING_SIDES_COLLAPSED_DP),
                    dpToPx(context, PADDING_TOP_BOTTOM_DP)
            );
            holder.textView.setEnabled(false);
            holder.textView.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return sections.size();
    }

    // =========================== ПУБЛИЧНЫЕ МЕТОДЫ ===========================
    /**
     * Изменяет состояние меню (развёрнуто/свёрнуто).
     * @param expanded true – меню развёрнуто, false – свёрнуто
     */
    public void setMenuExpanded(boolean expanded) {
        if (isMenuExpanded == expanded) return;
        isMenuExpanded = expanded;
        notifyItemRangeChanged(0, getItemCount());
    }

    // =========================== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ===========================
    /** Конвертирует dp в пиксели */
    private int dpToPx(Context context, int dp) {
        float density = context.getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }

    // =========================== VIEW HOLDER ===========================
    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView textView;
        ViewHolder(TextView itemView) {
            super(itemView);
            textView = itemView;
        }
    }
}
