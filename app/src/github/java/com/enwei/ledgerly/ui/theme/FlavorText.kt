package com.enwei.ledgerly.ui.theme

/** 只有 GitHub 版功能會用到的翻譯；Play 版的對應檔在 src/play。 */
object FlavorText {
    val translations: Map<String, Array<String>> = mapOf(
        "Unhide notifications" to arrayOf("알림 내용 표시", "Mostrar avisos", "Afficher contenu", "Inhalte zeigen", "เลิกซ่อนแจ้งเตือน", "Hiện nội dung TB"),
        "Android 15 hides some bank notices" to arrayOf("Android 15에서 일부 알림 숨김", "Android 15 oculta avisos", "Android 15 masque", "Android 15 blendet aus", "Android 15 ซ่อนบางแจ้งเตือน", "Android 15 ẩn một số TB"),
        "Hidden payment notices can be logged" to arrayOf("숨겨진 결제 알림 기록 가능", "Registra avisos ocultos", "Avis masqués actifs", "Versteckte aktiv", "บันทึกแจ้งเตือนที่ซ่อนได้", "Ghi được TB ẩn"),
        "Start pairing" to arrayOf("페어링 시작", "Iniciar", "Démarrer", "Starten", "เริ่มจับคู่", "Bắt đầu ghép"),
        "Pair with a code" to arrayOf("코드로 페어링", "Emparejar con código", "Associer par code", "Mit Code koppeln", "จับคู่ด้วยรหัส", "Ghép bằng mã"),
        "Open About phone" to arrayOf("휴대전화 정보 열기", "Acerca del teléfono", "À propos", "Über Telefon", "เกี่ยวกับโทรศัพท์", "Giới thiệu máy"),
        "Open Developer options" to arrayOf("개발자 옵션 열기", "Opciones desarrollador", "Options dév.", "Entwickleroptionen", "ตัวเลือกนักพัฒนา", "Tùy chọn nhà PT"),
    )

    fun unhideTitle(s: LedgerlyStrings): String = s.tr("解除通知隱藏", "Unhide notifications", "通知の非表示を解除")

    fun unhideSubtitle(s: LedgerlyStrings, done: Boolean): String =
        if (done) s.tr("隱藏的付款通知也能記帳", "Hidden payment notices can be logged", "非表示の通知も記録できます")
        else s.tr("Android 15 會隱藏部分銀行通知", "Android 15 hides some bank notices", "Android 15 は一部の通知を隠します")

    fun adapt(s: LedgerlyStrings, language: Int): LedgerlyStrings = s
}
