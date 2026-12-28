package com.emudroid

data class RomFile(
    val uri: String,              // content:// (SAF) ou file://
    val name: String,             // nome do arquivo com extensao
    val console: Console,
    val size: Long,
    val lastModified: Long
) {
    /** Nome sem a extensao, usado para exibicao e pastas de save. */
    val baseName: String
        get() {
            val dot = name.lastIndexOf('.')
            return if (dot > 0) name.substring(0, dot) else name
        }
}
