package com.example.btt7_todo_vtask

import android.app.Application
import com.example.btt7_todo_vtask.di.AppContainer

class TodoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

