package com.example.setupformaps.application

import android.animation.ObjectAnimator
import android.widget.Button
import com.example.setupformaps.R

/**
 * ButtonClickManager is only used in MainMenuActivity, where more complicated
 * button behavior is needed.
 * Buttons are enabled or disabled based on  noteEntered and destinationEntered
 * and their colors are adjusted as well
 */
class ButtonClickManager {

    /**
     * set these values to false, to enforce the correct order
     * for debugging/testing, ive set them to true
     */
    private var noteEntered = true
    private var destinationEntered = true

    fun setNoteEntered(boolean: Boolean) {
        noteEntered = boolean
    }

    fun getNoteEntered(): Boolean {
        return noteEntered
    }

    fun setDestinationEntered(boolean: Boolean) {
        destinationEntered = boolean
    }

    fun getDestinationEntered(): Boolean {
        return destinationEntered
    }


    /**
     * checks which tasks have been done already
     * tasks MUST proceed in this order: set destination -> enter note -> begin route
     * if a button is clicked before the previous task is done, it should not send to
     * its associated activity. Instead, animate the button to indicate something is wrong
     * When a button is clicked, it will check if it is allowed to be clicked
     *
     * returns false if the button.id does not match any of the main menu buttons,
     * as it is only meant to be used for main menu buttons
     */
    fun isClickAllowed(button: Button): Boolean {

        /**
         * navigation requires both a note and a destination
         * to be set.
         */
        if (button.id == R.id.navigation_button_id) {
            if (noteEntered && destinationEntered) {
                return true
            }
        }
        /**
         * place should be entered first, no prerequisite.
         */
        else if (button.id == R.id.place_button_id) {
            return true
        }
        /**
         * note should only be entered if destination is set
         */
        else if (button.id == R.id.note_button_id) {
            if (destinationEntered) {
                return true
            }
        }
        /**
         * if none of the button id's match, this function should not be called
         * return false to be safe/consistency
         */

        return false


    }

    /**
     * makes a button vibrate when clicked
     * called to indicate the button cant be used yet
     */
    fun animateButton(buttonToAnimate: Button) {

        ObjectAnimator.ofFloat(
            buttonToAnimate,
            "translationX",
            0f, -25f, 25f, -20f, 20f, -10f, 10f, -5f, 5f, 0f
        ).apply {
            duration = 500
            start()
        }
    }

}



