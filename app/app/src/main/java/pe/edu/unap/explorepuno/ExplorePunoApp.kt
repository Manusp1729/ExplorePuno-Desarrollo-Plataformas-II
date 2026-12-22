package pe.edu.unap.explorepuno

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/** Arranca Hilt: desde aquí se crean los objetos que piden los ViewModels y repositorios. */
@HiltAndroidApp
class ExplorePunoApp : Application()
