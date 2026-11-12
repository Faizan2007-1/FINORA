
package com.example.finora

import android.os.Bundle
import android.view.View
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.navigation.NavOptions
import androidx.navigation.fragment.NavHostFragment
import androidx.navigation.ui.setupWithNavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.finora.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val tabHistory = mutableListOf<Int>()
    private var currentTabId: Int? = null
    private var suppressHistoryUpdate = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)

        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            val keyboardVisible = insets.isVisible(WindowInsetsCompat.Type.ime())

            view.setPadding(
                systemBars.left,
                systemBars.top,
                systemBars.right,
                if (keyboardVisible) ime.bottom else systemBars.bottom
            )

            binding.bottomNavigation.visibility =
                if (keyboardVisible) View.GONE else View.VISIBLE

            insets
        }

        val navHostFragment = supportFragmentManager
            .findFragmentById(R.id.nav_host_fragment) as NavHostFragment

        val navController = navHostFragment.navController

        binding.bottomNavigation.setupWithNavController(navController)

        currentTabId = navController.currentDestination?.id

        // Track bottom navigation tab history
        navController.addOnDestinationChangedListener { _, destination, _ ->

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

        // Handle physical/system Back button
        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {

                override fun handleOnBackPressed() {

                    val currentDestination =
                        navController.currentDestination?.id

                    val isBottomTab =
                        currentDestination != null &&
                                binding.bottomNavigation.menu.findItem(currentDestination) != null

                    if (isBottomTab && tabHistory.isNotEmpty()) {

                        val previousTabId = tabHistory.removeAt(tabHistory.lastIndex)

                        suppressHistoryUpdate = true

                        try {
                            val navOptions = NavOptions.Builder()
                                .setLaunchSingleTop(true)
                                .setRestoreState(true)
                                .setPopUpTo(
                                    navController.graph.findStartDestination().id,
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

                        // Normal Back behavior for other screens
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        )
    }
}
