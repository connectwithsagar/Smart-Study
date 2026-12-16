package com.example.smartstudy.ui.scan

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.activityViewModels
import androidx.navigation.fragment.findNavController
import com.example.smartstudy.R
import com.example.smartstudy.databinding.FragmentScanBinding

class ScanFragment : Fragment() {
    private var _binding: FragmentScanBinding? = null
    private var imageCapture: ImageCapture? = null
    private val study: ScanViewModel by activityViewModels()
    private val permission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startCamera()
        else _binding?.tvInstruction?.text = "Camera unavailable. Enter notes manually."
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val binding = FragmentScanBinding.inflate(inflater, container, false)
        _binding = binding
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = _binding ?: return
        binding.btnCapture.isEnabled = false
        binding.btnManual.setOnClickListener {
            study.clearResults()
            findNavController().navigate(R.id.action_scanFragment_to_resultFragment)
        }
        binding.btnCapture.setOnClickListener { capture() }
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera()
        } else permission.launch(Manifest.permission.CAMERA)
    }

    private fun startCamera() {
        val binding = _binding ?: return
        val context = context ?: return
        val provider = ProcessCameraProvider.getInstance(context)
        provider.addListener({
            if (_binding !== binding) return@addListener
            try {
                val camera = provider.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(binding.viewFinder.surfaceProvider) }
                val capture = ImageCapture.Builder().setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY).build()
                camera.unbindAll()
                camera.bindToLifecycle(viewLifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, capture)
                imageCapture = capture
                binding.btnCapture.isEnabled = true
            } catch (e: Exception) {
                binding.tvInstruction.text = "Camera unavailable. Enter notes manually."
            }
        }, ContextCompat.getMainExecutor(context))
    }

    private fun capture() {
        val binding = _binding ?: return
        val capture = imageCapture ?: return
        binding.viewFinder.display?.rotation?.let { capture.targetRotation = it }
        binding.btnCapture.isEnabled = false
        binding.btnManual.isEnabled = false
        binding.loadingLayout.visibility = View.VISIBLE
        capture.takePicture(ContextCompat.getMainExecutor(requireContext()), object : ImageCapture.OnImageCapturedCallback() {
            override fun onCaptureSuccess(image: ImageProxy) {
                try {
                    if (_binding !== binding) return
                    val rotation = image.imageInfo.rotationDegrees
                    val bitmap = image.toBitmap()
                    study.processImage(bitmap, rotation)
                    findNavController().navigate(R.id.action_scanFragment_to_resultFragment)
                } catch (e: Exception) {
                    if (_binding === binding) showCaptureError(binding)
                } finally {
                    image.close()
                }
            }

            override fun onError(exception: ImageCaptureException) {
                if (_binding === binding) showCaptureError(binding)
            }
        })
    }

    private fun showCaptureError(binding: FragmentScanBinding) {
        binding.loadingLayout.visibility = View.GONE
        binding.btnCapture.isEnabled = true
        binding.btnManual.isEnabled = true
        Toast.makeText(context, "Unable to capture the image. Try again.", Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        imageCapture = null
        _binding = null
        super.onDestroyView()
    }
}
