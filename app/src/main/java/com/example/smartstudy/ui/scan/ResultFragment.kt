package com.example.smartstudy.ui.scan

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.smartstudy.R
import com.example.smartstudy.ai.AIBrain
import com.example.smartstudy.databinding.FragmentResultBinding

class ResultFragment : Fragment() {
    private var _binding: FragmentResultBinding? = null
    private val binding get() = _binding!!
    private val study: ScanViewModel by activityViewModels()

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentResultBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.toolbar.setNavigationOnClickListener { findNavController().navigateUp() }
        binding.etResult.filters = arrayOf(android.text.InputFilter.LengthFilter(AIBrain.MAX_TEXT_LENGTH))
        binding.btnSummarize.setOnClickListener {
            study.summarizeAndGenerateQuiz(binding.etResult.text.toString())
        }
        binding.btnQuiz.setOnClickListener {
            val summary = study.studySummary.value ?: return@setOnClickListener
            if (binding.etResult.text.toString().trim() != summary.originalText) {
                Toast.makeText(context, "Prepare your edited notes first.", Toast.LENGTH_SHORT).show()
            } else if (summary.questions.isNotEmpty()) {
                findNavController().navigate(R.id.action_resultFragment_to_quizFragment)
            }
        }
        study.extractedText.observe(viewLifecycleOwner) { text ->
            if (binding.etResult.text.isNullOrBlank() && text != null) binding.etResult.setText(text)
        }
        study.studySummary.observe(viewLifecycleOwner) { summary ->
            binding.summaryCard.visibility = if (summary == null) View.GONE else View.VISIBLE
            binding.tvSummary.text = summary?.summarizedText.orEmpty()
            binding.tvKeywords.text = summary?.keywords?.joinToString(" · ").orEmpty()
            binding.tvQuizCount.text = if (summary?.questions.isNullOrEmpty()) "No suitable quiz questions. Add more complete sentences." else "${summary!!.questions.size} practice questions ready"
            binding.btnQuiz.isEnabled = !summary?.questions.isNullOrEmpty()
        }
        study.isLoading.observe(viewLifecycleOwner) { loading ->
            binding.loadingOverlay.visibility = if (loading) View.VISIBLE else View.GONE
            binding.etResult.isEnabled = !loading
            binding.btnSummarize.isEnabled = !loading
        }
        study.error.observe(viewLifecycleOwner) { error ->
            binding.tvError.text = error.orEmpty()
            binding.tvError.visibility = if (error == null) View.GONE else View.VISIBLE
        }
    }
    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
