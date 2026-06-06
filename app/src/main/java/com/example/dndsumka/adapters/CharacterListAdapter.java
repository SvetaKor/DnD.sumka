package com.example.dndsumka.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.dndsumka.models.Character;
import com.example.dndsumka.R;

/**
 * Адаптер для отображения списка персонажей в каталоге.
 */
public class CharacterListAdapter extends ListAdapter<Character, CharacterListAdapter.CharacterViewHolder> {

    // =========================== ИНТЕРФЕЙС ===========================
    public interface OnCharacterClickListener {
        void onEditClick(Character character);
        void onDeleteClick(Character character);
    }

    // =========================== КОНСТАНТЫ ===========================
    private static final DiffUtil.ItemCallback<Character> DIFF_CALLBACK = new DiffUtil.ItemCallback<Character>() {
        @Override
        public boolean areItemsTheSame(@NonNull Character oldItem, @NonNull Character newItem) {
            return oldItem.getId().equals(newItem.getId());
        }

        @Override
        public boolean areContentsTheSame(@NonNull Character oldItem, @NonNull Character newItem) {
            return oldItem.getName().equals(newItem.getName())
                    && oldItem.getLevel() == newItem.getLevel()
                    && oldItem.getCharacterClass().equals(newItem.getCharacterClass());
        }
    };

    // =========================== ПОЛЯ ===========================
    private final OnCharacterClickListener listener;

    // =========================== КОНСТРУКТОР ===========================
    public CharacterListAdapter(OnCharacterClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    // =========================== МЕТОДЫ АДАПТЕРА ===========================
    @NonNull
    @Override
    public CharacterViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.character_list_item, parent, false);
        return new CharacterViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CharacterViewHolder holder, int position) {
        Character character = getItem(position);
        holder.bind(character, listener);
    }

    // =========================== VIEW HOLDER ===========================
    static class CharacterViewHolder extends RecyclerView.ViewHolder {
        private final TextView nameText;
        private final TextView classText;
        private final Button editButton;
        private final Button deleteButton;

        public CharacterViewHolder(@NonNull View itemView) {
            super(itemView);
            nameText = itemView.findViewById(R.id.characterName);
            classText = itemView.findViewById(R.id.characterClass);
            editButton = itemView.findViewById(R.id.editButton);
            deleteButton = itemView.findViewById(R.id.deleteButton);
        }

        /**
         * Привязывает данные персонажа к View и устанавливает обработчики кнопок.
         *
         * @param character объект персонажа
         * @param listener слушатель кликов
         */
        public void bind(Character character, OnCharacterClickListener listener) {
            nameText.setText(character.getName());
            classText.setText(character.getCharacterClass() + ", уровень " + character.getLevel());

            editButton.setEnabled(true);
            editButton.setOnClickListener(v -> listener.onEditClick(character));

            deleteButton.setEnabled(true);
            deleteButton.setOnClickListener(v -> listener.onDeleteClick(character));
        }
    }
}
