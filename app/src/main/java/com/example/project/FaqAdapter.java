package com.example.project;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class FaqAdapter extends RecyclerView.Adapter<FaqAdapter.ViewHolder> {
    public interface OnFaqClickListener {
        void onFaqClick(Faq faq);
    }

    private List<Faq> list;
    private OnFaqClickListener listener;

    public FaqAdapter(List<Faq> list) {
        this.list = list;
    }

    public FaqAdapter(List<Faq> list, OnFaqClickListener listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_faq, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Faq item = list.get(position);
        holder.tvCategory.setText(item.getCategory());
        holder.tvQuestion.setText(item.getQuestion());
        holder.tvAnswer.setText(item.getAnswer());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onFaqClick(item);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvCategory, tvQuestion, tvAnswer;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvCategory = itemView.findViewById(R.id.tvFaqCategory);
            tvQuestion = itemView.findViewById(R.id.tvFaqQuestion);
            tvAnswer = itemView.findViewById(R.id.tvFaqAnswer);
        }
    }
}
