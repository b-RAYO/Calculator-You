package com.forz.calculator.history

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.text.TextUtilsCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.forz.calculator.App
import com.forz.calculator.utils.HapticAndSound
import com.forz.calculator.R
import com.forz.calculator.databinding.ItemHistoryDataBinding
import java.time.LocalDateTime
//import java.time.Month
//import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import kotlin.properties.Delegates.notNull

interface HistoryDataActionListener {
    fun onExpressionTextClick(expression: String)
    fun onResultTextClick(result: String)
    fun onExpressionTextLongClick(expression: String)
    fun onResultTextLongClick(result: String)
    fun onCopyButtonClick(string: String)
    fun onShareButtonClick(string: String)
    fun onDeleteItemButtonClick(historyData: HistoryData)
}

class HistoryDataDiffCallback(
    private val oldList: List<HistoryData>,
    private val newList: List<HistoryData>
) : DiffUtil.Callback(){

    override fun getOldListSize(): Int {
        return oldList.size
    }

    override fun getNewListSize(): Int {
        return newList.size
    }

    override fun areItemsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        val oldHistoryData = oldList[oldItemPosition]
        val newHistoryData = newList[newItemPosition]
        return oldHistoryData.id == newHistoryData.id
    }

    override fun areContentsTheSame(oldItemPosition: Int, newItemPosition: Int): Boolean {
        val oldHistoryData = oldList[oldItemPosition]
        val newHistoryData = newList[newItemPosition]
        return oldHistoryData == newHistoryData
    }

}

@Suppress("DEPRECATION")
class HistoryDataAdapter(
    private val context: Context,
    private val actionListener: HistoryDataActionListener
) : RecyclerView.Adapter<HistoryDataAdapter.HistoryDataViewHolder>(),
    View.OnClickListener,
    View.OnLongClickListener
{

    private var hapticAndSound: HapticAndSound by notNull()

    private val historyService: HistoryService
        get() = (context.applicationContext as App).historyService

    var historyDataList: List<HistoryData> = emptyList()
        set(newValue) {
            val diffCallback = HistoryDataDiffCallback(field, newValue)
            val diffResult = DiffUtil.calculateDiff(diffCallback)
            field = newValue
            diffResult.dispatchUpdatesTo(this)
        }

    fun deleteHistoryData(historyData: HistoryData) {
        val index = historyDataList.indexOfFirst { it.id == historyData.id }
        val newHistoryDataList = ArrayList(historyDataList)
        newHistoryDataList.removeIf {it.id == historyData.id}
        historyDataList = newHistoryDataList
        historyService.deleteHistoryData(historyData.id)

        notifyItemRangeChanged(index, 2)
    }

    fun addHistoryDataUpdate(){
        notifyItemRangeChanged(0, 2)
    }

    override fun onClick(v: View) {
        val historyData = v.tag as HistoryData
        when (v.id){
            R.id.expressionText -> {
                actionListener.onExpressionTextClick(historyData.expression)
                hapticAndSound.vibrateEffectClick()
            }
            R.id.resultText -> {
                actionListener.onResultTextClick(historyData.result)
                hapticAndSound.vibrateEffectClick()
            }
        }
    }
    override fun onLongClick(v: View): Boolean {
        val historyData = v.tag as HistoryData
        when (v.id){
            R.id.expressionText -> {
                actionListener.onExpressionTextLongClick(historyData.expression)
            }
            R.id.resultText -> {
                actionListener.onResultTextLongClick(historyData.result)
            }
        }
        return true
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HistoryDataViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        val binding = ItemHistoryDataBinding.inflate(inflater, parent, false)

        val views: Array<View> = arrayOf(
            binding.expressionText,
            binding.resultText
        )

        hapticAndSound = HapticAndSound(parent.context, views)
        hapticAndSound.setSoundEffects()

        binding.expressionText.setOnClickListener(this)
        binding.resultText.setOnClickListener(this)
        binding.expressionText.setOnLongClickListener(this)
        binding.resultText.setOnLongClickListener(this)

        return HistoryDataViewHolder(binding)
    }

    override fun getItemCount(): Int {
        return historyDataList.size
    }

    private var lastDateTime: LocalDateTime? = null
    override fun onBindViewHolder(holder: HistoryDataViewHolder, position: Int) {
        val locale = context.resources.configuration.locale
        val isRTL = TextUtilsCompat.getLayoutDirectionFromLocale(locale) == ViewCompat.LAYOUT_DIRECTION_RTL

        val historyData = historyDataList[position]
        with(holder.binding) {
            holder.itemView.tag = historyData
            expressionText.tag = historyData
            resultText.tag = historyData

            toolbar.setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.copy -> {
                        actionListener.onCopyButtonClick(combineExpressionAndResult(historyData.expression, historyData.result))
                        true
                    }
                    R.id.share -> {
                        actionListener.onShareButtonClick(combineExpressionAndResult(historyData.expression, historyData.result))
                        true
                    }
                    R.id.delete -> {
                        actionListener.onDeleteItemButtonClick(historyData)
                        true
                    }
                    else -> false
                }
            }

           lastDateTime = if (position > 0) historyDataList[position - 1].dateTime else null
            val startsNewDay = lastDateTime == null ||
            lastDateTime!!.toLocalDate() != historyData.dateTime.toLocalDate()
            
            dividingLine.visibility = if (startsNewDay && position > 0) View.VISIBLE else View.GONE
            dateText.visibility = View.VISIBLE
            dateText.text = formatDateTime(historyData.dateTime)

            if (isRTL){
                expressionText.gravity = Gravity.BOTTOM or Gravity.END
                resultText.gravity = Gravity.BOTTOM or Gravity.END
            }

            expressionText.text = historyData.expression
            resultText.text = historyData.result

            lastDateTime = historyData.dateTime
        }
    }

   private val dateTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd/MM/yy HH:mm:ss")

    private fun formatDateTime(dateTime: LocalDateTime): String{
    return dateTime.format(dateTimeFormatter)
}
    class HistoryDataViewHolder(
        val binding: ItemHistoryDataBinding
    ) : RecyclerView.ViewHolder(binding.root)

    private fun combineExpressionAndResult(expression: String, result: String): String{
        return "$expression = $result"
    }
}
