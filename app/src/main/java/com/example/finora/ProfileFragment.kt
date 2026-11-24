
package com.example.finora

import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialException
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
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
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
                    requireContext().contentResolver.takePersistableUriPermission(
                        uri,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                } catch (_: Exception) {
                    // Temporary permission may still be available.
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

        binding.btnDeleteAccount.setOnClickListener {
            showDeleteAccountConfirmation()
        }
    }

    // ---------------------------------------------------------
    // CUSTOM DIALOG UI
    // ---------------------------------------------------------

    private fun dp(value: Int): Int {
        return (value * resources.displayMetrics.density).toInt()
    }

    private fun createDialogContainer(): LinearLayout {
        return LinearLayout(requireContext()).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(
                dp(24),
                dp(24),
                dp(24),
                dp(12)
            )
            background = GradientDrawable().apply {
                setColor(Color.rgb(23, 35, 56))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(1), Color.rgb(49, 68, 91))
            }
        }
    }

    private fun createDialogTitle(title: String): TextView {
        return TextView(requireContext()).apply {
            text = title
            textSize = 21f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
    }

    private fun createDialogMessage(message: String): TextView {
        return TextView(requireContext()).apply {
            text = message
            textSize = 14f
            setTextColor(Color.rgb(190, 202, 218))
            gravity = Gravity.CENTER
            setLineSpacing(dp(4).toFloat(), 1f)
        }
    }

    private fun createDialogButton(
        text: String,
        backgroundColor: Int,
        textColor: Int
    ): MaterialButton {
        return MaterialButton(requireContext()).apply {
            this.text = text
            textSize = 14f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            cornerRadius = dp(12)
            setTextColor(textColor)
            backgroundTintList = ColorStateList.valueOf(backgroundColor)
            minHeight = dp(48)
            insetTop = 0
            insetBottom = 0
        }
    }

    private fun addDialogSpacing(
        parent: LinearLayout,
        height: Int
    ) {
        parent.addView(
            View(requireContext()),
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(height)
            )
        )
    }

    private fun showCustomDialog(
        content: LinearLayout,
        cancelable: Boolean = true
    ): androidx.appcompat.app.AlertDialog {
        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setView(content)
            .setCancelable(cancelable)
            .create()

        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawableResource(
                android.R.color.transparent
            )

            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.90f).toInt(),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        dialog.show()
        return dialog
    }

    // ---------------------------------------------------------
    // PROFILE
    // ---------------------------------------------------------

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

    // ---------------------------------------------------------
    // PROFILE PHOTO UPLOAD
    // ---------------------------------------------------------

    private fun uploadSelectedPhoto(uri: Uri) {
        viewLifecycleOwner.lifecycleScope.launch {
            setPhotoLoading(true)

            try {
                val imageBytes = withContext(Dispatchers.IO) {
                    compressImage(uri)
                }

                val uploadResult = authRepository.uploadProfilePhoto(
                    imageBytes,
                    "image/jpeg"
                )

                val photoUrl = uploadResult.getOrThrow()

                authRepository.updateProfilePhoto(photoUrl).getOrThrow()

                binding.ivProfilePhoto.load(photoUrl) {
                    crossfade(true)
                    transformations(CircleCropTransformation())
                }

                binding.ivProfilePhoto.visibility = View.VISIBLE
                binding.tvProfileInitials.visibility = View.GONE

                showToast("Profile picture updated successfully!")

            } catch (e: Exception) {
                showToast(
                    e.message ?: "Photo upload failed. Please try again.",
                    Toast.LENGTH_LONG
                )
            } finally {
                if (_binding != null) {
                    setPhotoLoading(false)
                }
            }
        }
    }

    // ---------------------------------------------------------
    // DELETE CONFIRMATION DIALOG
    // ---------------------------------------------------------

    private fun showDeleteAccountConfirmation() {

        val container = createDialogContainer()

        container.addView(createDialogTitle("Delete Account?"))

        addDialogSpacing(container, 14)

        container.addView(
            createDialogMessage(
                "Are you absolutely sure?\n\n" +
                        "Your FINORA profile, transactions, budgets, " +
                        "savings goals, insights and profile photos " +
                        "will be permanently deleted.\n\n" +
                        "This action cannot be undone."
            )
        )

        addDialogSpacing(container, 22)

        val buttonRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }

        val cancelButton = createDialogButton(
            "Cancel",
            Color.rgb(43, 57, 76),
            Color.WHITE
        )

        val continueButton = createDialogButton(
            "Continue",
            Color.rgb(54, 214, 165),
            Color.rgb(11, 25, 35)
        )

        buttonRow.addView(
            cancelButton,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        buttonRow.addView(
            View(requireContext()),
            LinearLayout.LayoutParams(dp(12), 1)
        )

        buttonRow.addView(
            continueButton,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        container.addView(buttonRow)

        val dialog = showCustomDialog(container)

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        continueButton.setOnClickListener {
            dialog.dismiss()
            authenticateDeviceBeforeDeletion()
        }
    }

    // ---------------------------------------------------------
    // DEVICE BIOMETRIC / PIN AUTHENTICATION
    // ---------------------------------------------------------

    private fun authenticateDeviceBeforeDeletion() {

        val authenticators =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.DEVICE_CREDENTIAL
            } else {
                BiometricManager.Authenticators.BIOMETRIC_STRONG
            }

        val biometricManager = BiometricManager.from(requireContext())

        when (biometricManager.canAuthenticate(authenticators)) {

            BiometricManager.BIOMETRIC_SUCCESS -> {
                showDeviceAuthenticationPrompt(authenticators)
            }

            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> {
                showToast(
                    "Please set up fingerprint, face unlock or a device PIN first.",
                    Toast.LENGTH_LONG
                )
            }

            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> {
                showToast(
                    "This device does not support the required biometric authentication.",
                    Toast.LENGTH_LONG
                )
            }

            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> {
                showToast(
                    "Device authentication is temporarily unavailable.",
                    Toast.LENGTH_LONG
                )
            }

            else -> {
                showToast(
                    "Device authentication is not available. Account deletion cancelled.",
                    Toast.LENGTH_LONG
                )
            }
        }
    }

    private fun showDeviceAuthenticationPrompt(authenticators: Int) {

        val executor = ContextCompat.getMainExecutor(requireContext())

        val biometricPrompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {

                override fun onAuthenticationSucceeded(
                    result: BiometricPrompt.AuthenticationResult
                ) {
                    super.onAuthenticationSucceeded(result)

                    if (_binding != null) {
                        showToast("Device verification successful.")
                        chooseReauthenticationMethod()
                    }
                }

                override fun onAuthenticationError(
                    errorCode: Int,
                    errString: CharSequence
                ) {
                    super.onAuthenticationError(errorCode, errString)

                    if (_binding != null) {
                        showToast(
                            "Device verification cancelled. Account deletion stopped."
                        )
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()

                    if (_binding != null) {
                        showToast("Authentication failed. Try again.")
                    }
                }
            }
        )

        val promptBuilder = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Verify Device Owner")
            .setSubtitle(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    "Use fingerprint, face unlock or your device PIN"
                } else {
                    "Use your enrolled fingerprint or face"
                }
            )
            .setAllowedAuthenticators(authenticators)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            promptBuilder.setNegativeButtonText("Cancel")
        }

        biometricPrompt.authenticate(promptBuilder.build())
    }

    // ---------------------------------------------------------
    // CHOOSE FIREBASE REAUTHENTICATION METHOD
    // ---------------------------------------------------------

    private fun chooseReauthenticationMethod() {

        val firebaseUser = FirebaseAuth.getInstance().currentUser

        if (firebaseUser == null) {
            showToast("Please login again.", Toast.LENGTH_LONG)
            return
        }

        val providers = firebaseUser.providerData.map {
            it.providerId
        }

        val hasPassword = EmailAuthProvider.PROVIDER_ID in providers
        val hasGoogle = GoogleAuthProvider.PROVIDER_ID in providers

        when {
            hasPassword && hasGoogle -> {

                val container = createDialogContainer()

                container.addView(
                    createDialogTitle("Verify Your Identity")
                )

                addDialogSpacing(container, 10)

                container.addView(
                    createDialogMessage(
                        "Choose how you want to verify your account."
                    )
                )

                addDialogSpacing(container, 22)

                val emailButton = createDialogButton(
                    "Continue with Email & Password",
                    Color.rgb(54, 214, 165),
                    Color.rgb(11, 25, 35)
                )

                container.addView(
                    emailButton,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                    )
                )

                addDialogSpacing(container, 12)

                val googleButton = createDialogButton(
                    "Continue with Google",
                    Color.rgb(43, 57, 76),
                    Color.WHITE
                )

                container.addView(
                    googleButton,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(50)
                    )
                )

                addDialogSpacing(container, 12)

                val cancelButton = createDialogButton(
                    "Cancel",
                    Color.rgb(58, 32, 40),
                    Color.rgb(255, 119, 119)
                )

                container.addView(
                    cancelButton,
                    LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        dp(46)
                    )
                )

                val dialog = showCustomDialog(container)

                emailButton.setOnClickListener {
                    dialog.dismiss()
                    showPasswordDialog()
                }

                googleButton.setOnClickListener {
                    dialog.dismiss()
                    reauthenticateWithGoogle()
                }

                cancelButton.setOnClickListener {
                    dialog.dismiss()
                }
            }

            hasPassword -> showPasswordDialog()

            hasGoogle -> reauthenticateWithGoogle()

            else -> showToast(
                "Your account sign-in method is not supported.",
                Toast.LENGTH_LONG
            )
        }
    }

    // ---------------------------------------------------------
    // PASSWORD VERIFICATION DIALOG
    // ---------------------------------------------------------

    private fun showPasswordDialog() {

        val container = createDialogContainer()

        container.addView(createDialogTitle("Verify Password"))

        addDialogSpacing(container, 10)

        container.addView(
            createDialogMessage(
                "Enter your current account password to continue."
            )
        )

        addDialogSpacing(container, 20)

        val passwordInput = EditText(requireContext()).apply {
            hint = "Enter your password"
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(139, 154, 173))
            inputType = InputType.TYPE_CLASS_TEXT or
                    InputType.TYPE_TEXT_VARIATION_PASSWORD

            setPadding(
                dp(16),
                dp(14),
                dp(16),
                dp(14)
            )

            background = GradientDrawable().apply {
                setColor(Color.rgb(11, 18, 32))
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), Color.rgb(54, 75, 99))
            }
        }

        container.addView(
            passwordInput,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(54)
            )
        )

        addDialogSpacing(container, 20)

        val buttonRow = LinearLayout(requireContext()).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        val cancelButton = createDialogButton(
            "Cancel",
            Color.rgb(43, 57, 76),
            Color.WHITE
        )

        val verifyButton = createDialogButton(
            "Verify",
            Color.rgb(54, 214, 165),
            Color.rgb(11, 25, 35)
        )

        buttonRow.addView(
            cancelButton,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        buttonRow.addView(
            View(requireContext()),
            LinearLayout.LayoutParams(dp(12), 1)
        )

        buttonRow.addView(
            verifyButton,
            LinearLayout.LayoutParams(0, dp(48), 1f)
        )

        container.addView(buttonRow)

        val dialog = showCustomDialog(container)

        cancelButton.setOnClickListener {
            dialog.dismiss()
        }

        verifyButton.setOnClickListener {

            val password = passwordInput.text.toString()

            if (password.isBlank()) {
                passwordInput.error = "Password is required."
                return@setOnClickListener
            }

            dialog.dismiss()
            performAccountDeletion(password, null)
        }
    }

    // ---------------------------------------------------------
    // GOOGLE REAUTHENTICATION
    // ---------------------------------------------------------

    private fun reauthenticateWithGoogle() {

        viewLifecycleOwner.lifecycleScope.launch {

            try {
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId(
                        getString(R.string.default_web_client_id)
                    )
                    .setAutoSelectEnabled(false)
                    .build()

                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()

                val credentialManager = CredentialManager.create(
                    requireContext()
                )

                val result = credentialManager.getCredential(
                    requireContext(),
                    request
                )

                val credential = result.credential

                if (
                    credential is CustomCredential &&
                    credential.type ==
                    GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
                ) {
                    val googleCredential =
                        GoogleIdTokenCredential.createFrom(credential.data)

                    performAccountDeletion(
                        password = null,
                        googleIdToken = googleCredential.idToken
                    )
                } else {
                    showToast(
                        "Google verification failed. Please try again.",
                        Toast.LENGTH_LONG
                    )
                }

            } catch (e: GetCredentialException) {
                showToast(
                    "Google verification cancelled or failed.",
                    Toast.LENGTH_LONG
                )
            } catch (e: Exception) {
                showToast(
                    e.message ?: "Unable to verify with Google.",
                    Toast.LENGTH_LONG
                )
            }
        }
    }

    // ---------------------------------------------------------
    // PERFORM ACCOUNT DELETION
    // ---------------------------------------------------------

    private fun performAccountDeletion(
        password: String?,
        googleIdToken: String?
    ) {

        viewLifecycleOwner.lifecycleScope.launch {

            setDeleteLoading(true)

            try {
                val result = withContext(Dispatchers.IO) {
                    authRepository.deleteAccount(
                        password = password,
                        googleIdToken = googleIdToken
                    )
                }

                result.getOrThrow()

                if (_binding == null) return@launch

                Toast.makeText(
                    requireContext(),
                    "Your FINORA account has been deleted.",
                    Toast.LENGTH_LONG
                ).show()

                val navOptions = NavOptions.Builder()
                    .setPopUpTo(R.id.nav_graph, true)
                    .build()

                findNavController().navigate(
                    R.id.loginFragment,
                    null,
                    navOptions
                )

            } catch (e: Exception) {
                showToast(
                    e.message ?: "Account deletion failed. Please try again.",
                    Toast.LENGTH_LONG
                )
            } finally {
                if (_binding != null) {
                    setDeleteLoading(false)
                }
            }
        }
    }

    // ---------------------------------------------------------
    // IMAGE COMPRESSION
    // ---------------------------------------------------------

    private fun compressImage(uri: Uri): ByteArray {

        val resolver = requireContext().contentResolver

        val bounds = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }

        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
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
        } ?: throw Exception(
            "Unable to open image. Please try another photo."
        )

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
            throw Exception(
                "Image is too large. Please select another photo."
            )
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

    // ---------------------------------------------------------
    // LOADING STATES
    // ---------------------------------------------------------

    private fun setPhotoLoading(isLoading: Boolean) {

        binding.progressBarPhoto.visibility =
            if (isLoading) View.VISIBLE else View.GONE

        binding.btnChangePhoto.isEnabled = !isLoading
        binding.btnLogout.isEnabled = !isLoading
        binding.btnDeleteAccount.isEnabled = !isLoading
    }

    private fun setDeleteLoading(isLoading: Boolean) {

        binding.progressBarDelete.visibility =
            if (isLoading) View.VISIBLE else View.GONE

        binding.btnDeleteAccount.isEnabled = !isLoading
        binding.btnLogout.isEnabled = !isLoading
        binding.btnChangePhoto.isEnabled = !isLoading

        binding.btnDeleteAccount.text =
            if (isLoading) "Deleting Account..." else "Delete My Account"
    }

    // ---------------------------------------------------------
    // TOAST
    // ---------------------------------------------------------

    private fun showToast(
        message: String,
        duration: Int = Toast.LENGTH_SHORT
    ) {
        if (_binding != null) {
            Toast.makeText(
                requireContext(),
                message,
                duration
            ).show()
        }
    }

    // ---------------------------------------------------------
    // LOGOUT
    // ---------------------------------------------------------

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
                showToast("Logout failed. Please try again.")
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
