
package com.example.finora

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavOptions
import androidx.navigation.fragment.findNavController
import coil.load
import coil.transform.CircleCropTransformation
import com.example.finora.data.repository.AuthRepositoryImpl
import com.example.finora.databinding.FragmentProfileBinding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class ProfileFragment : Fragment() {

    private var _binding: FragmentProfileBinding? = null
    private val binding get() = _binding!!

    private val authRepository = AuthRepositoryImpl()

    private val photoPicker =
        registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->

            if (uri != null) {

                try {
                    requireContext().contentResolver
                        .takePersistableUriPermission(
                            uri,
                            android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                } catch (e: Exception) {
                    // Temporary read permission may still be available.
                }

                uploadSelectedPhoto(uri)
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        _binding = FragmentProfileBinding.inflate(
            inflater,
            container,
            false
        )

        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        observeUserProfile()

        binding.btnLogout.setOnClickListener {
            logoutUser()
        }

        binding.btnChangePhoto.setOnClickListener {
            photoPicker.launch(arrayOf("image/*"))
        }
    }

    private fun observeUserProfile() {

        viewLifecycleOwner.lifecycleScope.launch {

            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {

                authRepository.currentUser.collect { profile ->

                    val name = profile?.fullName
                        ?.trim()
                        ?.takeIf { it.isNotEmpty() }
                        ?: "User"

                    binding.tvProfileName.text = name
                    binding.tvProfileEmail.text = profile?.email ?: ""

                    binding.tvProfileInitials.text =
                        name.firstOrNull()?.uppercase() ?: "U"

                    val photoUrl = profile?.photoUrl.orEmpty()

                    if (photoUrl.isNotBlank()) {

                        binding.ivProfilePhoto.load(photoUrl) {

                            crossfade(true)
                            transformations(CircleCropTransformation())

                            listener(
                                onSuccess = { _, _ ->
                                    binding.ivProfilePhoto.visibility = View.VISIBLE
                                    binding.tvProfileInitials.visibility = View.GONE
                                },
                                onError = { _, _ ->
                                    binding.ivProfilePhoto.visibility = View.GONE
                                    binding.tvProfileInitials.visibility = View.VISIBLE
                                }
                            )
                        }

                    } else {

                        binding.ivProfilePhoto.visibility = View.GONE
                        binding.tvProfileInitials.visibility = View.VISIBLE
                    }
                }
            }
        }
    }

    private fun uploadSelectedPhoto(uri: Uri) {

        viewLifecycleOwner.lifecycleScope.launch {

            setPhotoLoading(true)

            try {

                val imageBytes = withContext(Dispatchers.IO) {
                    compressImage(uri)
                }

                val uploadResult = withContext(Dispatchers.IO) {
                    authRepository.uploadProfilePhoto(
                        imageBytes,
                        "image/jpeg"
                    )
                }

                val photoUrl = uploadResult.getOrThrow()

                authRepository.updateProfilePhoto(photoUrl)
                    .getOrThrow()

                binding.ivProfilePhoto.load(photoUrl) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                }

                binding.ivProfilePhoto.visibility = View.VISIBLE
                binding.tvProfileInitials.visibility = View.GONE

                Toast.makeText(
                    requireContext(),
                    "Profile picture updated successfully!",
                    Toast.LENGTH_SHORT
                ).show()

            } catch (e: Exception) {

                Toast.makeText(
                    requireContext(),
                    e.message ?: "Photo upload failed. Please try again.",
                    Toast.LENGTH_LONG
                ).show()

            } finally {

                if (_binding != null) {
                    setPhotoLoading(false)
                }
            }
        }
    }

    private fun compressImage(uri: Uri): ByteArray {

        val resolver = requireContext().contentResolver

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        val boundsDecoded = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }

        if (boundsDecoded == null && bounds.outWidth <= 0) {
            throw Exception("Unable to read image. Please select another photo.")
        }

        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            throw Exception("Selected file is not a valid image.")
        }

        val options = BitmapFactory.Options().apply {
            inSampleSize = calculateInSampleSize(
                bounds.outWidth,
                bounds.outHeight,
                1024,
                1024
            )
        }

        val bitmap = resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, options)
        } ?: throw Exception("Unable to open image. Please try another photo.")

        val maxDimension = 512f

        val scale = minOf(
            maxDimension / bitmap.width,
            maxDimension / bitmap.height,
            1f
        )

        val resizedBitmap = if (scale < 1f) {

            Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * scale).toInt().coerceAtLeast(1),
                (bitmap.height * scale).toInt().coerceAtLeast(1),
                true
            )

        } else {
            bitmap
        }

        val output = ByteArrayOutputStream()
        var quality = 90

        do {

            output.reset()

            resizedBitmap.compress(
                Bitmap.CompressFormat.JPEG,
                quality,
                output
            )

            quality -= 10

        } while (output.size() > 900 * 1024 && quality >= 40)

        if (bitmap !== resizedBitmap) {
            bitmap.recycle()
        }

        resizedBitmap.recycle()

        if (output.size() > 1024 * 1024) {
            throw Exception("Image is too large. Please select another photo.")
        }

        return output.toByteArray()
    }

    private fun calculateInSampleSize(
        width: Int,
        height: Int,
        reqWidth: Int,
        reqHeight: Int
    ): Int {

        var sampleSize = 1

        if (height > reqHeight || width > reqWidth) {

            val halfHeight = height / 2
            val halfWidth = width / 2

            while (
                halfHeight / sampleSize >= reqHeight &&
                halfWidth / sampleSize >= reqWidth
            ) {
                sampleSize *= 2
            }
        }

        return sampleSize
    }

    private fun setPhotoLoading(isLoading: Boolean) {

        binding.progressBarPhoto.visibility =
            if (isLoading) View.VISIBLE else View.GONE

        binding.btnChangePhoto.isEnabled = !isLoading
        binding.btnLogout.isEnabled = !isLoading
    }

    private fun logoutUser() {

        viewLifecycleOwner.lifecycleScope.launch {

            try {

                authRepository.logout()

                val navOptions = NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build()

                findNavController().navigate(
                    R.id.loginFragment,
                    null,
                    navOptions
                )

            } catch (e: Exception) {

                Toast.makeText(
                    requireContext(),
                    "Logout failed. Please try again.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
