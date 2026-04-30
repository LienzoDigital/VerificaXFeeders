package com.lienzodigital.verificadorxfeeders

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Main : Screen("main")
    object SiteData : Screen("site_data")
    object Measure : Screen("measure")
    object SavedResults : Screen("saved_results")
}
