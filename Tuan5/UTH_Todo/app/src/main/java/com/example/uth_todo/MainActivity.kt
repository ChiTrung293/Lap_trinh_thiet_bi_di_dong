package com.example.uth_todo

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.core.content.ContextCompat
import com.example.uth_todo.data.model.TaskItem
import com.example.uth_todo.data.repository.TaskRepository
import com.example.uth_todo.ui.components.AddTaskBottomSheet
import com.example.uth_todo.ui.components.BottomBarWithFab
import com.example.uth_todo.ui.components.GuestNameDialog
import com.example.uth_todo.ui.screens.*
import com.example.uth_todo.ui.theme.UTH_TodoTheme
import com.example.uth_todo.ui.viewmodel.AddEditTaskViewModel
import com.example.uth_todo.ui.viewmodel.HomeViewModel
import com.example.uth_todo.ui.viewmodel.MainViewModel
import com.example.uth_todo.ui.viewmodel.NotificationViewModel
import com.example.uth_todo.ui.viewmodel.TaskDetailViewModel
import com.example.uth_todo.ui.viewmodel.TaskListViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingTaskId by mutableStateOf<String?>(null)

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _: Boolean -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        handleDeepLink(intent)

        setContent {
            // Single Source of Truth Repository dùng chung cho tất cả ViewModel MVVM
            val taskRepository = remember { TaskRepository() }
            val viewModel = remember { MainViewModel(applicationContext) }
            val homeViewModel = remember { HomeViewModel(taskRepository) }
            val taskListViewModel = remember { TaskListViewModel(taskRepository) }
            val addEditTaskViewModel = remember { AddEditTaskViewModel(taskRepository) }
            val taskDetailViewModel = remember { TaskDetailViewModel(taskRepository) }
            val notificationViewModel = remember {
                NotificationViewModel(autoStartCountdown = false)
            }

            val userState by viewModel.userUiState.collectAsState()
            val selectedTab by viewModel.selectedTab.collectAsState()
            val tasks by viewModel.tasks.collectAsState()
            val apiTasks by taskRepository.tasks.collectAsState()
            val notifications by notificationViewModel.notifications.collectAsState()
            val primaryColor by viewModel.primaryThemeColor.collectAsState()
            val isDarkTheme by viewModel.isDarkTheme.collectAsState()

            // Snackbar tập trung duy nhất (One-shot events + tự đóng khi đổi tab)
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(Unit) {
                launch {
                    viewModel.snackbarEvents.collect { msg ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                    }
                }
                launch {
                    taskRepository.operationEvents.collect { msg ->
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                    }
                }
            }

            // Tự hủy snackbar hiện tại mỗi khi chuyển sang tab khác để không lặp lại popup cũ
            LaunchedEffect(selectedTab) {
                snackbarHostState.currentSnackbarData?.dismiss()
            }

            // State quản lý BottomSheet Firebase (dành cho Deep Link tới Firebase Task)
            var showAddTaskSheet by remember { mutableStateOf(false) }
            var taskToEdit by remember { mutableStateOf<TaskItem?>(null) }

            // State điều hướng các màn hình MVVM (Chi tiết & Thêm mới/Sửa)
            var selectedDetailTask by remember { mutableStateOf<Pair<Int, String>?>(null) }
            var showAddEditScreen by remember { mutableStateOf(false) }

            var showAuthScreen by remember { mutableStateOf(!userState.isLoggedIn) }

            // Chỉ xin quyền thông báo an toàn; không tự đăng nhập Khách âm thầm để luôn hỏi tên tạm hoặc chọn Google
            LaunchedEffect(Unit) {
                checkNotificationPermission()
            }

            // Xử lý Deep Link mở trực tiếp màn hình Chi tiết Task hoặc Firebase Task
            LaunchedEffect(pendingTaskId, tasks, apiTasks) {
                val id = pendingTaskId
                if (!id.isNullOrEmpty()) {
                    val intId = id.toIntOrNull()
                    val matchedApiTask = if (intId != null) apiTasks.find { it.id == intId } else null
                    val matchedFirebaseTask = tasks.find { it.id == id }

                    when {
                        matchedApiTask != null -> {
                            selectedDetailTask = matchedApiTask.id to "Trang chủ"
                            pendingTaskId = null
                        }
                        matchedFirebaseTask != null -> {
                            taskToEdit = matchedFirebaseTask
                            showAddTaskSheet = true
                            pendingTaskId = null
                        }
                    }
                }
            }

            UTH_TodoTheme(
                primaryColor = primaryColor,
                darkTheme = isDarkTheme
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    when {
                        showAuthScreen -> {
                            if (userState.isLoggedIn) {
                                BackHandler { showAuthScreen = false }
                            }
                            AuthScreen(
                                viewModel = viewModel,
                                canDismiss = userState.isLoggedIn,
                                onDismiss = { showAuthScreen = false },
                                onAuthSuccess = { showAuthScreen = false }
                            )
                        }

                        // Màn hình Thêm mới / Chỉnh sửa theo MVVM (có Lịch chọn Thứ/Ngày/Tháng)
                        showAddEditScreen -> {
                            BackHandler { showAddEditScreen = false }
                            AddEditTaskScreen(
                                viewModel = addEditTaskViewModel,
                                onCancel = { showAddEditScreen = false },
                                onSaved = { showAddEditScreen = false }
                            )
                        }

                        // Màn hình Chi tiết công việc & Việc nhỏ theo MVVM
                        selectedDetailTask != null -> {
                            val (detailId, backLabel) = selectedDetailTask!!
                            BackHandler { selectedDetailTask = null }
                            TaskDetailScreen(
                                taskId = detailId,
                                backLabel = backLabel,
                                viewModel = taskDetailViewModel,
                                onBack = { selectedDetailTask = null },
                                onEditClick = { task ->
                                    addEditTaskViewModel.initForEdit(task)
                                    showAddEditScreen = true
                                }
                            )
                        }

                        else -> {
                            Scaffold(
                                modifier = Modifier.fillMaxSize(),
                                snackbarHost = { SnackbarHost(snackbarHostState) },
                                bottomBar = {
                                    BottomBarWithFab(
                                        selectedTab = selectedTab,
                                        onTabSelected = { viewModel.setSelectedTab(it) },
                                        onFabClick = {
                                            addEditTaskViewModel.initForCreate()
                                            showAddEditScreen = true
                                        }
                                    )
                                }
                            ) { innerPadding ->
                                Box(modifier = Modifier.padding(innerPadding)) {
                                    when (selectedTab) {
                                        0 -> HomeScreen(
                                            homeViewModel = homeViewModel,
                                            displayName = userState.displayName,
                                            avatarLetter = userState.initials,
                                            photoUrl = userState.photoUrl,
                                            hasNotification = notifications.isNotEmpty(),
                                            onAvatarClick = { viewModel.setSelectedTab(3) },
                                            onSeeAllClick = {
                                                taskListViewModel.onCategorySelected("Tất cả")
                                                viewModel.setSelectedTab(1)
                                            },
                                            onCategoryClick = { category ->
                                                taskListViewModel.onCategorySelected(category)
                                                viewModel.setSelectedTab(1)
                                            },
                                            onNotificationClick = { viewModel.setSelectedTab(2) },
                                            onTaskClick = { task ->
                                                selectedDetailTask = task.id to "Trang chủ"
                                            },
                                            onAddClick = {
                                                addEditTaskViewModel.initForCreate()
                                                showAddEditScreen = true
                                            }
                                        )
                                        1 -> TaskListScreen(
                                            taskListViewModel = taskListViewModel,
                                            onTaskClick = { apiTask ->
                                                selectedDetailTask = apiTask.id to "Danh sách"
                                            }
                                        )
                                        2 -> NotificationScreen(
                                            notificationViewModel = notificationViewModel,
                                            onAddTaskClick = {
                                                addEditTaskViewModel.initForCreate()
                                                showAddEditScreen = true
                                            },
                                            onReminderSettingsClick = {
                                                viewModel.setSelectedTab(3)
                                            }
                                        )
                                        3 -> SettingsFirebaseLabScreen(
                                            viewModel = viewModel,
                                            onSignOut = { showAuthScreen = true },
                                            onOpenAuthScreen = { showAuthScreen = true },
                                            onSyncApiToFirebase = { viewModel.syncApiTasksToFirebase(apiTasks) }
                                        )
                                    }
                                }

                                if (showAddTaskSheet) {
                                    AddTaskBottomSheet(
                                        initialTask = taskToEdit,
                                        onDismiss = {
                                            showAddTaskSheet = false
                                            taskToEdit = null
                                        },
                                        onAddTask = { task, uri ->
                                            viewModel.saveTask(task, uri)
                                        },
                                        onDeleteTask = { taskId ->
                                            viewModel.deleteTask(taskId)
                                        }
                                    )
                                }

                                // Fallback nếu thiết bị nâng cấp từ phiên ẩn danh cũ chưa có tên tạm thời
                                if (userState.isLoggedIn && userState.isAnonymous && !userState.hasGuestName) {
                                    GuestNameDialog(
                                        dismissible = false,
                                        secondaryActionText = "Đăng nhập tài khoản khác",
                                        onSecondaryAction = { showAuthScreen = true },
                                        onDismiss = {},
                                        onConfirm = { guestName ->
                                            viewModel.updateGuestDisplayName(guestName)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLink(intent)
    }

    private fun handleDeepLink(intent: Intent?) {
        val action = intent?.action
        val data = intent?.data
        if (Intent.ACTION_VIEW == action && data != null) {
            val taskId = data.lastPathSegment
            if (!taskId.isNullOrEmpty() && taskId != "open" && taskId != "download" && taskId != "share") {
                pendingTaskId = taskId
            }
        }
    }

    private fun checkNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
}
