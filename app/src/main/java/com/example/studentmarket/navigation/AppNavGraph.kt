package com.example.studentmarket.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.studentmarket.model.Product
import com.example.studentmarket.ui.screens.admin.AdminMainScreen
import com.example.studentmarket.ui.screens.auth.LoginScreen
import com.example.studentmarket.ui.screens.auth.RegisterScreen
import com.example.studentmarket.ui.screens.customer.*
import com.example.studentmarket.viewmodel.AuthViewModel
import com.example.studentmarket.viewmodel.ProductViewModel
import com.example.studentmarket.viewmodel.TransactionViewModel

@Composable
fun AppNavGraph(
    authViewModel: AuthViewModel = viewModel(),
    productViewModel: ProductViewModel = viewModel()
) {
    val navController = rememberNavController()
    val currentUser by authViewModel.currentUser.collectAsState()
    val approvedProducts by productViewModel.approvedProducts.collectAsState()
    var selectedProduct by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(Unit) {
        authViewModel.checkCurrentUser()
    }

    NavHost(navController = navController, startDestination = "login") {
        composable("login") {
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate("register") },
                onLoginSuccess = { role ->
                    val dest = if (role == "admin") "admin_dashboard" else "customer_main"
                    navController.navigate(dest) {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        composable("register") {
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate("customer_main") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }

        // Giao diện chính của Sinh viên gồm 5 Tab BottomBar
        composable("customer_main") {
            var currentTab by remember { mutableIntStateOf(0) }
            val uid = currentUser?.uid ?: ""

            Scaffold(
                bottomBar = {
                    NavigationBar(containerColor = Color.White) {
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF1565C0), selectedTextColor = Color(0xFF1565C0), indicatorColor = Color(0xFFE3F2FD), unselectedIconColor = Color(0xFF607D8B), unselectedTextColor = Color(0xFF607D8B)),
                            selected = currentTab == 0,
                            onClick = { currentTab = 0 },
                            icon = { Icon(Icons.Default.Home, contentDescription = null) },
                            label = { Text("Chợ") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF1565C0), selectedTextColor = Color(0xFF1565C0), indicatorColor = Color(0xFFE3F2FD), unselectedIconColor = Color(0xFF607D8B), unselectedTextColor = Color(0xFF607D8B)),
                            selected = currentTab == 1,
                            onClick = { currentTab = 1 },
                            icon = { Icon(Icons.Default.Favorite, contentDescription = null) },
                            label = { Text("Yêu thích") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF1565C0), selectedTextColor = Color(0xFF1565C0), indicatorColor = Color(0xFFE3F2FD), unselectedIconColor = Color(0xFF607D8B), unselectedTextColor = Color(0xFF607D8B)),
                            selected = currentTab == 2,
                            onClick = { currentTab = 2 },
                            icon = { Icon(Icons.Default.AddCircle, contentDescription = null) },
                            label = { Text("Đăng bán") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF1565C0), selectedTextColor = Color(0xFF1565C0), indicatorColor = Color(0xFFE3F2FD), unselectedIconColor = Color(0xFF607D8B), unselectedTextColor = Color(0xFF607D8B)),
                            selected = currentTab == 3,
                            onClick = { currentTab = 3 },
                            icon = { Icon(Icons.Default.ShoppingBag, contentDescription = null) },
                            label = { Text("Giao dịch") }
                        )
                        NavigationBarItem(
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = Color(0xFF1565C0), selectedTextColor = Color(0xFF1565C0), indicatorColor = Color(0xFFE3F2FD), unselectedIconColor = Color(0xFF607D8B), unselectedTextColor = Color(0xFF607D8B)),
                            selected = currentTab == 4,
                            onClick = { currentTab = 4 },
                            icon = { Icon(Icons.Default.Person, contentDescription = null) },
                            label = { Text("Hồ sơ") }
                        )
                    }
                }
            ) { innerPadding ->
                Box(modifier = Modifier.padding(innerPadding)) {
                    when (currentTab) {
                        0 -> HomeScreen(
                            currentUserId = uid,
                            onNotices = { navController.navigate("notices") },
                            productViewModel = productViewModel,
                            onProductClick = { productId ->
                                selectedProduct = approvedProducts.find { it.productId == productId }
                                if (selectedProduct != null) navController.navigate("product_detail")
                            }
                        )
                        1 -> FavoritesScreen(
                            currentUserId = uid,
                            productViewModel = productViewModel,
                            onProductClick = { productId ->
                                selectedProduct = approvedProducts.find { it.productId == productId }
                                if (selectedProduct != null) navController.navigate("product_detail")
                            }
                        )
                        2 -> CreateProductScreen(
                            currentUserId = uid,
                            productViewModel = productViewModel,
                            onPostSuccess = { navController.navigate("my_posts") }
                        )
                        3 -> {
                            val tradeVm: TransactionViewModel = viewModel(key = "trades_$uid")
                            TransactionScreen(uid, tradeVm) { productViewModel.loadMarketplaceData(uid) }
                        }
                        4 -> ProfileScreen(
                            currentUser = currentUser,
                            productViewModel = productViewModel,
                            onUserUpdated = { authViewModel.checkCurrentUser() },
                            onMyPosts = { navController.navigate("my_posts") },
                            onNotices = { navController.navigate("notices") },
                            onLogout = {
                                authViewModel.logout()
                                navController.navigate("login") { popUpTo(0) }
                            }
                        )
                    }
                }
            }
        }

        composable("notices") {
            ActivityNoticeScreen { navController.popBackStack() }
        }

        composable("my_posts") {
            Scaffold(topBar = { TextButton(onClick = { navController.popBackStack() }) { Text("← Quay lại") } }) { padding ->
                Box(Modifier.padding(padding)) {
                    MyPostsScreen(currentUserId = currentUser?.uid ?: "", productViewModel = productViewModel)
                }
            }
        }

        composable("product_detail") {
            val product = selectedProduct
            if (product != null) {
                val tradeVm: TransactionViewModel = viewModel()
                val tradeState by tradeVm.state.collectAsState()
                var showRequest by remember { mutableStateOf(false) }
                ProductDetailScreen(
                    product = product,
                    currentUserId = currentUser?.uid ?: "",
                    productViewModel = productViewModel,
                    onBack = { navController.popBackStack() },
                    onRequestBuyClick = {
                        showRequest = true
                    }
                )
                if (showRequest) {
                    AlertDialog(onDismissRequest = { if (!tradeState.busy) showRequest = false },
                        title = { Text("Gửi yêu cầu mua") },
                        text = { Text(tradeState.error ?: "Bạn sẽ thanh toán tiền mặt khi gặp trực tiếp người bán. Gửi yêu cầu không đồng nghĩa đã mua hàng.") },
                        confirmButton = { Button(enabled = !tradeState.busy, onClick = {
                            tradeVm.request(product.productId) {
                                showRequest = false
                                productViewModel.loadMarketplaceData(currentUser?.uid)
                                navController.popBackStack()
                            }
                        }) { Text(if (tradeState.busy) "Đang gửi..." else "Gửi yêu cầu") } },
                        dismissButton = { TextButton(enabled = !tradeState.busy, onClick = { showRequest = false }) { Text("Hủy") } })
                }
            }
        }

        composable("admin_dashboard") {
            val admin = currentUser
            if (admin != null && admin.role == "admin" && admin.status == "active") {
                AdminMainScreen(
                    currentUser = admin,
                    productViewModel = productViewModel,
                    onLogout = {
                        authViewModel.logout()
                        navController.navigate("login") { popUpTo(0) }
                    }
                )
            } else {
                LaunchedEffect(admin) {
                    authViewModel.logout()
                    navController.navigate("login") { popUpTo(0) }
                }
            }
        }
    }
}
