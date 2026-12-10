package com.eryzee.ruviia

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.database.sqlite.SQLiteException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.eryzee.ruviia.data.LedgerSnapshot
import com.eryzee.ruviia.data.OfflineLedgerRepository
import com.eryzee.ruviia.theme.RuviiaTheme
import com.eryzee.ruviia.ui.RuviiaApp
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var repository: OfflineLedgerRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        repository = OfflineLedgerRepository(applicationContext)
        setContent {
            RuviiaTheme {
                RuviiaApp(
                    onRefresh = { completion ->
                        ioExecutor.execute {
                            try {
                                val snapshot = repository.snapshot()
                                mainHandler.post { completion(snapshot, null, null) }
                            } catch (error: SQLiteException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            } catch (error: IllegalArgumentException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            } catch (error: IllegalStateException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            }
                        }
                    },
                    onAction = { action, completion ->
                        ioExecutor.execute {
                            try {
                                val result = action(repository)
                                val snapshot = repository.snapshot()
                                mainHandler.post { completion(snapshot, null, result) }
                            } catch (error: SQLiteException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            } catch (error: ArithmeticException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            } catch (error: IllegalArgumentException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            } catch (error: IllegalStateException) {
                                mainHandler.post {
                                    completion(null, error.message ?: getString(R.string.unspecified_error), null)
                                }
                            }
                        }
                    },
                )
            }
        }
    }

    override fun onDestroy() {
        ioExecutor.execute { repository.close() }
        ioExecutor.shutdown()
        super.onDestroy()
    }
}
