package com.example.myapplication

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView

class TransactionAdapter(
    private val onItemLongClick: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.TransactionViewHolder>() {

    private var transactions = listOf<Transaction>()

    fun submitList(list: List<Transaction>) {
        transactions = list
        notifyDataSetChanged()
    }

    inner class TransactionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val flTypeIcon: FrameLayout = itemView.findViewById(R.id.flTypeIcon)
        val ivTypeIcon: ImageView = itemView.findViewById(R.id.ivTypeIcon)
        val tvAmount: TextView = itemView.findViewById(R.id.tvAmount)
        val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        val tvNote: TextView = itemView.findViewById(R.id.tvNote)
        val tvDate: TextView = itemView.findViewById(R.id.tvDate)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TransactionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_transaction, parent, false)
        return TransactionViewHolder(view)
    }

    override fun onBindViewHolder(holder: TransactionViewHolder, position: Int) {
        val transaction = transactions[position]
        val context = holder.itemView.context
        
        val (iconRes, bgColorRes) = getCategoryIconAndColor(transaction)
        
        holder.ivTypeIcon.setImageResource(iconRes)
        holder.flTypeIcon.background = createCircleDrawable(context, bgColorRes)
        
        when (transaction.type) {
            TransactionType.INCOME -> {
                holder.tvAmount.text = "+¥${transaction.amount.format(2)}"
                holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.income))
            }
            TransactionType.EXPENSE -> {
                holder.tvAmount.text = "-¥${transaction.amount.format(2)}"
                holder.tvAmount.setTextColor(ContextCompat.getColor(context, R.color.expense))
            }
        }
        
        holder.tvCategory.text = transaction.category
        holder.tvNote.text = if (transaction.note.isEmpty()) "无备注" else transaction.note
        holder.tvDate.text = formatDate(transaction.date)
        
        holder.itemView.setOnLongClickListener {
            onItemLongClick(transaction)
            true
        }
    }

    override fun getItemCount(): Int = transactions.size

    private fun getCategoryIconAndColor(transaction: Transaction): Pair<Int, Int> {
        return when (transaction.type) {
            TransactionType.INCOME -> {
                when {
                    transaction.category.contains("工资") -> Pair(R.drawable.ic_income, R.color.primary_500)
                    transaction.category.contains("收款") -> Pair(R.drawable.ic_income, R.color.primary_500)
                    else -> Pair(R.drawable.ic_income, R.color.income)
                }
            }
            TransactionType.EXPENSE -> {
                when {
                    transaction.category.contains("餐饮") || transaction.category.contains("餐") || transaction.category.contains("饭") -> 
                        Pair(R.drawable.ic_food, R.color.food_color)
                    transaction.category.contains("交通") || transaction.category.contains("地铁") || transaction.category.contains("公交") || transaction.category.contains("打车") -> 
                        Pair(R.drawable.ic_transport, R.color.transport_color)
                    transaction.category.contains("购物") || transaction.category.contains("买") -> 
                        Pair(R.drawable.ic_shopping, R.color.shopping_color)
                    transaction.category.contains("娱乐") || transaction.category.contains("电影") || transaction.category.contains("游戏") -> 
                        Pair(R.drawable.ic_entertainment, R.color.entertainment_color)
                    else -> Pair(R.drawable.ic_expense, R.color.expense)
                }
            }
        }
    }

    private fun formatDate(dateStr: String): String {
        return try {
            val parts = dateStr.split(" ")
            if (parts.size >= 2) {
                val dateParts = parts[0].split("-")
                val timeParts = parts[1].split(":")
                if (dateParts.size >= 3 && timeParts.size >= 2) {
                    "${dateParts[1]}月${dateParts[2]}日 ${timeParts[0]}:${timeParts[1]}"
                } else {
                    dateStr
                }
            } else {
                dateStr
            }
        } catch (e: Exception) {
            dateStr
        }
    }

    private fun Double.format(decimals: Int): String {
        return String.format("%.${decimals}f", this)
    }
    
    private fun createCircleDrawable(context: android.content.Context, colorResId: Int): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(ContextCompat.getColor(context, colorResId))
        }
    }
}
