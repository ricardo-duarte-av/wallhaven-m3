package pt.aguiarvieira.fram3

/**
 * Opens links from other apps. It is [MainActivity] in a task of its own (see the manifest): in the
 * app's task, going back from the wallpaper would show the app as it was left, not the other app.
 */
class LinkActivity : MainActivity()
