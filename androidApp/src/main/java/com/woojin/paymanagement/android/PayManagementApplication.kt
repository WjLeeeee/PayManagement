package com.woojin.paymanagement.android

import android.app.Application
import com.woojin.paymanagement.database.DatabaseDriverFactory
import com.woojin.paymanagement.initKoin
import com.woojin.paymanagement.utils.PreferencesManager
import org.koin.dsl.module

/**
 * 재부팅·프로세스 종료 후 화면 없이 뜨는 알림 리스너·반복거래 Worker도 Koin을 쓸 수 있게 여기서 먼저 시작.
 * 화면 전용 의존성(파일·결제 등)은 MainActivity의 App()이 나중에 추가함.
 */
class PayManagementApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(
            module {
                single { DatabaseDriverFactory(context = this@PayManagementApplication) }
                single { PreferencesManager(context = this@PayManagementApplication) }
            }
        )
    }
}
