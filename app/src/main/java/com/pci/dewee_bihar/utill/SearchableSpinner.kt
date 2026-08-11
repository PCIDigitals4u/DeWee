package com.pci.dewee_bihar.utill

import android.content.Context
import android.view.LayoutInflater
import android.widget.*
import androidx.appcompat.app.AlertDialog
import com.pci.dewee_bihar.R

object SearchableSpinner {

    fun show(
        context:      Context,
        title:        String,
        items:        List<String>,
        selectedItem: String? = null,
        onSelected:   (index: Int, item: String) -> Unit
    ) {
        val filteredList = items.toMutableList()

        val view       = LayoutInflater.from(context).inflate(R.layout.dialog_searchable_spinner, null)
        val searchView = view.findViewById<SearchView>(R.id.searchView)
        val listView   = view.findViewById<ListView>(R.id.listView)

        val adapter = ArrayAdapter(context, android.R.layout.simple_list_item_single_choice, filteredList)
        listView.adapter    = adapter
        listView.choiceMode = ListView.CHOICE_MODE_SINGLE

        if (selectedItem != null) {
            val idx = items.indexOf(selectedItem)
            if (idx >= 0) { listView.setItemChecked(idx, true); listView.setSelection(idx) }
        }

        val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(view)
            .setNegativeButton("Cancel", null)
            .create()

        searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?) = false
            override fun onQueryTextChange(newText: String?): Boolean {
                val query = newText?.lowercase()?.trim() ?: ""
                filteredList.clear()
                filteredList.addAll(
                    if (query.isEmpty()) items
                    else items.filter { it.lowercase().contains(query) }
                )
                adapter.notifyDataSetChanged()
                listView.clearChoices()
                return true
            }
        })

        listView.setOnItemClickListener { _, _, position, _ ->
            if (position >= filteredList.size) return@setOnItemClickListener
            val selected      = filteredList[position]
            val originalIndex = items.indexOf(selected)
            if (originalIndex >= 0) onSelected(originalIndex, selected)
            dialog.dismiss()
        }

        dialog.show()   // ✅
    }
}