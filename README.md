# NoteMap-Kotlin

https://github.com/Kinda-Andrew/NoteMap-Kotlin
TO RUN CODE:
A file called secrets.properties was uploaded to canvas. When trying to run the code in android studio, place it in the project files, so that the google maps APIs authenticate. i.e NoteMap-Kotlin\secrets.properties. It contains the API key necessary.

TO ACCESS ARCHIVE
To access the note archive, first run the code on an emulated device, and enter and save a note at least once.
Afterwards, open the devices files by click on the three vertical dots, and then “Open in Device Explorer”

The path for the archive is data\data\com.example.setupformaps\files\notes\note_1796242153105.txt
The actually file name will be different, but every note saved will be in the /notes folder
Each note has its timestamp in ms as its name, like note_1796242153105.txt

TESTING NOTEMAP:
We have idle notifications set at every 5 minutes, but by changing a constant you can make them any time desired.
See application/Constants const val IDLE_TIMEOUT_MS = 300000, which is currently 5 minutes. Setting it to 5000, or 5 seconds,
will trigger it much faster so you don't have to wait 5 minutes.

deviation notifications will require you to uncomment some code. At line 447 in NavigationActivity, there is block of commented out code that sets the user's location to a nearby location,
forcing a deviation notification.

At line 428 NavigationActivity, there is code that simulates user movement along the path. Make sure the previous code is commented again, as both cannot work at the same time.
This will simulate an arrival notification, once the simulated user arrives
