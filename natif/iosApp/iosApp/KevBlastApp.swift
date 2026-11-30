import SwiftUI
import ComposeApp

/// Coquille iOS : toute l'interface est le jeu partagé (Compose Multiplatform), en plein écran.
@main
struct KevBlastApp: App {
    var body: some SwiftUI.Scene {
        WindowGroup {
            GameView()
                .ignoresSafeArea()
                .statusBarHidden(true)
                .persistentSystemOverlays(.hidden)
                .preferredColorScheme(.dark)
        }
    }
}

struct GameView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
