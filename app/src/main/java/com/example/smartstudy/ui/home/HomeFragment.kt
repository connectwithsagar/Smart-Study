package com.example.smartstudy.ui.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.example.smartstudy.R
import com.example.smartstudy.data.local.AppDatabase
import com.example.smartstudy.databinding.FragmentHomeBinding
import com.example.smartstudy.ui.scan.ScanViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

class HomeFragment : Fragment() {
    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val study: ScanViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnWriteNotes.setOnClickListener {
            study.clearResults()
            findNavController().navigate(R.id.resultFragment)
        }
        binding.btnScanNotes.setOnClickListener {
            study.clearResults()
            findNavController().navigate(R.id.scanFragment)
        }
        binding.btnProgress.setOnClickListener { findNavController().navigate(R.id.analyticsFragment) }
        val dao = AppDatabase.getDatabase(requireContext()).noteDao()
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                dao.getAllNotes().collect { notes ->
                    binding.cardTitle.text = notes.size.toString()
                    binding.averageScore.text = if (notes.isEmpty()) "—" else "${notes.map { it.quizScore }.average().toInt()}%"
                }
            }
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
