package com.example.eventmanager;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

/** Shows the sessions of one event. */
public class SessionAdapter extends RecyclerView.Adapter<SessionAdapter.VH> {

    public interface OnSessionClickListener {
        void onSessionClick(Session session);
    }

    private List<Session> items = new ArrayList<>();
    private final OnSessionClickListener listener;

    public SessionAdapter(OnSessionClickListener listener) {
        this.listener = listener;
    }

    static class VH extends RecyclerView.ViewHolder {
        final TextView tvTime;
        final TextView tvName;
        final TextView tvMeta;
        final TextView tvType;

        VH(View v) {
            super(v);
            tvTime = v.findViewById(R.id.tvSessionTime);
            tvName = v.findViewById(R.id.tvSessionName);
            tvMeta = v.findViewById(R.id.tvSessionMeta);
            tvType = v.findViewById(R.id.tvSessionType);
        }
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_session, parent, false);
        return new VH(v);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Session s = items.get(position);
        holder.tvTime.setText(s.getTime());
        holder.tvName.setText(s.getName());
        holder.tvType.setText(s.getType());

        // Speaker and room are optional: show this line only when at least one is present
        StringBuilder meta = new StringBuilder();
        if (!s.getSpeaker().isEmpty()) meta.append(s.getSpeaker());
        if (!s.getRoom().isEmpty()) {
            if (meta.length() > 0) meta.append("  ·  ");
            meta.append(s.getRoom());
        }
        holder.tvMeta.setText(meta.toString());
        holder.tvMeta.setVisibility(meta.length() == 0 ? View.GONE : View.VISIBLE);

        holder.itemView.setOnClickListener(v -> listener.onSessionClick(s));
    }

    public void submit(List<Session> list) {
        items = list;
        notifyDataSetChanged();
    }
}
