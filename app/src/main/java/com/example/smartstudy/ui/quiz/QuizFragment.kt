package com.example.smartstudy.ui.quiz

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.smartstudy.R
import com.example.smartstudy.ai.QuestionType
import com.example.smartstudy.data.local.AppDatabase
import com.example.smartstudy.databinding.FragmentQuizBinding
import com.example.smartstudy.ui.scan.ScanViewModel
import com.google.android.material.button.MaterialButton

class QuizFragment : Fragment() {
    private var _binding: FragmentQuizBinding? = null
    private val binding get() = _binding!!
    private val study: ScanViewModel by activityViewModels()
    private var selected: String? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentQuizBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val session = study.quizSession
        if (session == null || session.questions.isEmpty()) {
            Toast.makeText(context, "Prepare notes to start a quiz.", Toast.LENGTH_SHORT).show()
            findNavController().navigateUp()
            return
        }
        val dao = AppDatabase.getDatabase(requireContext()).noteDao()
        binding.btnSubmit.setOnClickListener {
            if (session.complete) {
                study.saveQuiz(dao)
                return@setOnClickListener
            }
            val q = session.current ?: return@setOnClickListener
            val answer = if (q.type == QuestionType.MCQ) selected.orEmpty() else binding.etAnswer.text.toString()
            val correct = session.submit(answer)
            if (correct == null) {
                Toast.makeText(context, "Select or enter an answer.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, if (correct) "Correct!" else "Answer: ${q.correctAnswer}", Toast.LENGTH_SHORT).show()
                display()
                if (session.complete) study.saveQuiz(dao)
            }
        }
        display()
        study.saveState.observe(viewLifecycleOwner) { status ->
            if (!session.complete) return@observe
            binding.btnSubmit.isEnabled = status != ScanViewModel.SaveState.SAVING
            binding.btnSubmit.text = when (status) {
                ScanViewModel.SaveState.SAVING -> "Saving…"
                ScanViewModel.SaveState.FAILED -> "Retry saving"
                ScanViewModel.SaveState.SAVED -> "Saved"
                else -> "Save result"
            }
            if (status == ScanViewModel.SaveState.SAVED && findNavController().currentDestination?.id == R.id.quizFragment) {
                Toast.makeText(context, "Quiz saved: ${session.percentage}%", Toast.LENGTH_LONG).show()
                if (!findNavController().popBackStack(R.id.homeFragment, false)) {
                    findNavController().navigate(R.id.homeFragment)
                }
                study.clearResults()
            }
        }
        if (session.complete && study.saveState.value == ScanViewModel.SaveState.IDLE) study.saveQuiz(dao)
    }

    private fun display() {
        val session = study.quizSession ?: return
        selected = null
        binding.quizProgress.progress = session.answered * 100 / session.questions.size
        binding.optionsContainer.removeAllViews()
        binding.etAnswer.text?.clear()
        val q = session.current
        if (q == null) {
            binding.tvQuestionCount.text = "Quiz complete"
            binding.tvQuestionText.text = "${session.correct} of ${session.questions.size} correct · ${session.percentage}%"
            binding.optionsContainer.visibility = View.GONE
            binding.tilAnswer.visibility = View.GONE
            binding.btnSubmit.text = "Save result"
            return
        }
        binding.tvQuestionCount.text = "Question ${session.answered + 1} of ${session.questions.size}"
        binding.tvQuestionText.text = q.questionText
        binding.optionsContainer.visibility = if (q.type == QuestionType.MCQ) View.VISIBLE else View.GONE
        binding.tilAnswer.visibility = if (q.type == QuestionType.MCQ) View.GONE else View.VISIBLE
        q.options.forEach { option ->
            val button = MaterialButton(requireContext(), null, com.google.android.material.R.attr.materialButtonOutlinedStyle)
            button.text = option
            button.isCheckable = true
            button.setOnClickListener {
                selected = option
                for (i in 0 until binding.optionsContainer.childCount) {
                    val child = binding.optionsContainer.getChildAt(i) as MaterialButton
                    child.isChecked = child === button
                }
            }
            binding.optionsContainer.addView(button)
        }
    }

    override fun onDestroyView() {
        _binding = null
        super.onDestroyView()
    }
}
