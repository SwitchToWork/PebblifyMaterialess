"""Exercise the actual Camera2 session and virtual front/rear cameras on the emulator."""
import re
import sys
from pathlib import Path

from run_android_formatting import run_instrumentation, source

PACKAGE = 'app.materialless.camera2test'


def generate(out):
    session = source('org/telegram/messenger/camera/Camera2Session.java')
    session = re.sub(r'^(?:package |import (?:androidx|org\.telegram)\.).*$', '', session, flags=re.M)
    session = session.replace('@NonNull ', '').replace('app.exteraless.chats.', '')
    # Observe the requests accepted by Android without replacing the capture session.
    session = session.replace('public class Camera2Session {', '''public class Camera2Session {
        volatile int submissions;
        volatile CaptureRequest previewRequest, stillRequest;
        Surface previewSurface() { return surface; }
    ''')
    session = session.replace('captureSession.setRepeatingRequest(captureRequestBuilder.build(),',
                              'captureSession.setRepeatingRequest(previewRequest = captureRequestBuilder.build(),')
    session = re.sub(r'(captureSession\.setRepeatingRequest\(.*?\);)', r'\1 submissions++;', session)
    session = session.replace('captureSession.capture(captureRequestBuilder.build(),',
                              'captureSession.capture(stillRequest = captureRequestBuilder.build(),')
    (out / 'Camera2Session.java').write_text('package ' + PACKAGE + ';\n' + session, 'utf8')
    test = Path(__file__).with_name('android') / 'Camera2Test.java'
    (out / test.name).write_bytes(test.read_bytes())


if __name__ == '__main__':
    run_instrumentation(sys.argv[1], PACKAGE, 'Camera2Test', 'camera2', generate,
                        permissions=['android.permission.CAMERA'],
                        components='<activity android:name=".Camera2Test$Host" android:theme="@android:style/Theme.Material.NoActionBar"/>')
