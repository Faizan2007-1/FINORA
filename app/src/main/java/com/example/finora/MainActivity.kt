
package com.example.finora

import android.graphics.Rect
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.navigation.NavOptions
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import com.example.finora.data.remote.FirebaseManager
import com.example.finora.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val tabHistory = mutableListOf<Int>()
    private var currentTabId: Int? = null
    private var suppressHistoryUpdate = false

    private var isKeyboardVisible = false
    private var isAuthScreen = false

    private val visibleFrame = Rect()

    private val keyboardLayoutListener =
        ViewTreeObserver.OnGlobalLayoutListener {

            val rootView = binding.root

            rootView.getWindowVisibleDisplayFrame(visibleFrame)

            val screenHeight = rootView.rootView.height
            val visibleHeight = visibleFrame.height()
            val heightDifference = screenHeight - visibleHeight

            val keyboardHeightThreshold =
                (200 * resources.displayMetrics.density).toInt()

            isKeyboardVisible =
                heightDifference > keyboardHeightThreshold

            updateBottomNavigationVisibility()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.root.viewTreeObserver.addOnGlobalLayoutListener(
            keyboardLayoutListener
        )

        val navHostFragment =
            supportFragmentManager.findFragmentById(
                R.id.nav_host_fragment
            ) as NavHostFragment

        val navController = navHostFragment.navController

        val firebaseUser = FirebaseManager.auth.currentUser

        val isVerifiedUser =
            firebaseUser != null && firebaseUser.isEmailVerified

        if (firebaseUser != null && !firebaseUser.isEmailVerified) {
            FirebaseManager.auth.signOut()
        }

        val navGraph = navController.navInflater
            .inflate(R.navigation.nav_graph)

        navGraph.setStartDestination(
            if (isVerifiedUser) {
                R.id.dashboardFragment
            } else {
                R.id.loginFragment
            }
        )

        navController.graph = navGraph

        binding.bottomNavigation.setupWithNavController(navController)

        currentTabId = navController.currentDestination?.id

        navController.addOnDestinationChangedListener {
                _, destination, _ ->

            isAuthScreen =
                destination.id == R.id.loginFragment ||
                        destination.id == R.id.signupFragment

            updateBottomNavigationVisibility()

            val isBottomTab =
                binding.bottomNavigation.menu.findItem(destination.id) != null

            if (isBottomTab) {
                if (!suppressHistoryUpdate &&
                    currentTabId != null &&
                    currentTabId != destination.id
                ) {
                    tabHistory.add(currentTabId!!)
                }

                currentTabId = destination.id
            }
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    val currentDestination =
                        navController.currentDestination?.id

                    val isBottomTab =
                        currentDestination != null &&
                                binding.bottomNavigation.menu
                                    .findItem(currentDestination) != null

                    if (isBottomTab && tabHistory.isNotEmpty()) {

                        val previousTabId =
                            tabHistory.removeAt(tabHistory.lastIndex)

                        suppressHistoryUpdate = true

                        try {
                            val navOptions = NavOptions.Builder()
                                .setLaunchSingleTop(true)
                                .setRestoreState(true)
                                .setPopUpTo(
                                    navController.graph
                                        .findStartDestination().id,
                                    false,
                                    true
                                )
                                .build()

                            navController.navigate(
                                previousTabId,
                                null,
                                navOptions
                            )

                        } finally {
                            suppressHistoryUpdate = false
                        }

                    } else {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        )
    }

    private fun updateBottomNavigationVisibility() {

        val shouldShowNavigation =
            !isKeyboardVisible && !isAuthScreen

        binding.bottomNavigation.visibility =
            if (shouldShowNavigation) View.VISIBLE else View.GONE

        binding.bottomNavigationDivider.visibility =
            if (shouldShowNavigation) View.VISIBLE else View.GONE
    }

    override fun onDestroy() {
        if (binding.root.viewTreeObserver.isAlive) {
            binding.root.viewTreeObserver.removeOnGlobalLayoutListener(
                keyboardLayoutListener
            )
        }

        super.onDestroy()
    }
}
