.class Lapp/a17/assistant/MainActivity$1;
.super Ljava/lang/Object;
.source "MainActivity.java"

# interfaces
.implements Landroid/speech/RecognitionListener;


# annotations
.annotation system Ldalvik/annotation/EnclosingMethod;
    value = Lapp/a17/assistant/MainActivity;->toggleTalk()V
.end annotation

.annotation system Ldalvik/annotation/InnerClass;
    accessFlags = 0x0
    name = null
.end annotation


# instance fields
.field final synthetic this$0:Lapp/a17/assistant/MainActivity;

.field private final synthetic val$current:Landroid/speech/SpeechRecognizer;


# direct methods
.method constructor <init>(Lapp/a17/assistant/MainActivity;Landroid/speech/SpeechRecognizer;)V
    .registers 3

    .line 173
    iput-object p1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    iput-object p2, p0, Lapp/a17/assistant/MainActivity$1;->val$current:Landroid/speech/SpeechRecognizer;

    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    return-void
.end method


# virtual methods
.method public onBeginningOfSpeech()V
    .registers 1

    .line 175
    return-void
.end method

.method public onBufferReceived([B)V
    .registers 2

    .line 175
    return-void
.end method

.method public onEndOfSpeech()V
    .registers 3

    .line 176
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->recognizer:Landroid/speech/SpeechRecognizer;
    invoke-static {v0}, Lapp/a17/assistant/MainActivity;->access$0(Lapp/a17/assistant/MainActivity;)Landroid/speech/SpeechRecognizer;

    move-result-object v0

    iget-object v1, p0, Lapp/a17/assistant/MainActivity$1;->val$current:Landroid/speech/SpeechRecognizer;

    if-ne v0, v1, :cond_11

    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    const-string v1, "Finishing transcription\u2026"

    # invokes: Lapp/a17/assistant/MainActivity;->voiceNote(Ljava/lang/String;)V
    invoke-static {v0, v1}, Lapp/a17/assistant/MainActivity;->access$1(Lapp/a17/assistant/MainActivity;Ljava/lang/String;)V

    :cond_11
    return-void
.end method

.method public onError(I)V
    .registers 5

    .line 178
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->recognizer:Landroid/speech/SpeechRecognizer;
    invoke-static {v0}, Lapp/a17/assistant/MainActivity;->access$0(Lapp/a17/assistant/MainActivity;)Landroid/speech/SpeechRecognizer;

    move-result-object v0

    iget-object v1, p0, Lapp/a17/assistant/MainActivity$1;->val$current:Landroid/speech/SpeechRecognizer;

    if-ne v0, v1, :cond_29

    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # invokes: Lapp/a17/assistant/MainActivity;->stopListen()V
    invoke-static {v0}, Lapp/a17/assistant/MainActivity;->access$2(Lapp/a17/assistant/MainActivity;)V

    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    new-instance v1, Ljava/lang/StringBuilder;

    const-string v2, "Offline speech didn\u2019t finish (Android code "

    invoke-direct {v1, v2}, Ljava/lang/StringBuilder;-><init>(Ljava/lang/String;)V

    invoke-virtual {v1, p1}, Ljava/lang/StringBuilder;->append(I)Ljava/lang/StringBuilder;

    move-result-object p1

    const-string v1, "). Try again or type."

    invoke-virtual {p1, v1}, Ljava/lang/StringBuilder;->append(Ljava/lang/String;)Ljava/lang/StringBuilder;

    move-result-object p1

    invoke-virtual {p1}, Ljava/lang/StringBuilder;->toString()Ljava/lang/String;

    move-result-object p1

    # invokes: Lapp/a17/assistant/MainActivity;->voiceNote(Ljava/lang/String;)V
    invoke-static {v0, p1}, Lapp/a17/assistant/MainActivity;->access$1(Lapp/a17/assistant/MainActivity;Ljava/lang/String;)V

    :cond_29
    return-void
.end method

.method public onEvent(ILandroid/os/Bundle;)V
    .registers 3

    .line 177
    return-void
.end method

.method public onPartialResults(Landroid/os/Bundle;)V
    .registers 2

    .line 177
    return-void
.end method

.method public onReadyForSpeech(Landroid/os/Bundle;)V
    .registers 3

    .line 174
    iget-object p1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->recognizer:Landroid/speech/SpeechRecognizer;
    invoke-static {p1}, Lapp/a17/assistant/MainActivity;->access$0(Lapp/a17/assistant/MainActivity;)Landroid/speech/SpeechRecognizer;

    move-result-object p1

    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->val$current:Landroid/speech/SpeechRecognizer;

    if-ne p1, v0, :cond_11

    iget-object p1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    const-string v0, "Listening on this phone\u2026"

    # invokes: Lapp/a17/assistant/MainActivity;->voiceNote(Ljava/lang/String;)V
    invoke-static {p1, v0}, Lapp/a17/assistant/MainActivity;->access$1(Lapp/a17/assistant/MainActivity;Ljava/lang/String;)V

    :cond_11
    return-void
.end method

.method public onResults(Landroid/os/Bundle;)V
    .registers 4

    .line 180
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->recognizer:Landroid/speech/SpeechRecognizer;
    invoke-static {v0}, Lapp/a17/assistant/MainActivity;->access$0(Lapp/a17/assistant/MainActivity;)Landroid/speech/SpeechRecognizer;

    move-result-object v0

    iget-object v1, p0, Lapp/a17/assistant/MainActivity$1;->val$current:Landroid/speech/SpeechRecognizer;

    if-eq v0, v1, :cond_b

    return-void

    .line 181
    :cond_b
    const-string v0, "results_recognition"

    invoke-virtual {p1, v0}, Landroid/os/Bundle;->getStringArrayList(Ljava/lang/String;)Ljava/util/ArrayList;

    move-result-object p1

    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # invokes: Lapp/a17/assistant/MainActivity;->stopListen()V
    invoke-static {v0}, Lapp/a17/assistant/MainActivity;->access$2(Lapp/a17/assistant/MainActivity;)V

    .line 182
    if-eqz p1, :cond_4f

    invoke-virtual {p1}, Ljava/util/ArrayList;->isEmpty()Z

    move-result v0

    if-nez v0, :cond_4f

    const/4 v0, 0x0

    invoke-virtual {p1, v0}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;

    move-result-object v1

    if-eqz v1, :cond_4f

    iget-object v1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->input:Landroid/widget/EditText;
    invoke-static {v1}, Lapp/a17/assistant/MainActivity;->access$3(Lapp/a17/assistant/MainActivity;)Landroid/widget/EditText;

    move-result-object v1

    invoke-virtual {p1, v0}, Ljava/util/ArrayList;->get(I)Ljava/lang/Object;

    move-result-object p1

    check-cast p1, Ljava/lang/CharSequence;

    invoke-static {v1,p1}, Lapp/a17/assistant/Chats;->dictate(Landroid/widget/EditText;Ljava/lang/CharSequence;)V

    iget-object p1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->input:Landroid/widget/EditText;
    invoke-static {p1}, Lapp/a17/assistant/MainActivity;->access$3(Lapp/a17/assistant/MainActivity;)Landroid/widget/EditText;

    move-result-object p1

    iget-object v0, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    # getter for: Lapp/a17/assistant/MainActivity;->input:Landroid/widget/EditText;
    invoke-static {v0}, Lapp/a17/assistant/MainActivity;->access$3(Lapp/a17/assistant/MainActivity;)Landroid/widget/EditText;

    move-result-object v0

    invoke-virtual {v0}, Landroid/widget/EditText;->length()I

    move-result v0

    invoke-virtual {p1, v0}, Landroid/widget/EditText;->setSelection(I)V

    iget-object p1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    const-string v0, "Review what Luma heard, then tap Send."

    # invokes: Lapp/a17/assistant/MainActivity;->voiceNote(Ljava/lang/String;)V
    invoke-static {p1, v0}, Lapp/a17/assistant/MainActivity;->access$1(Lapp/a17/assistant/MainActivity;Ljava/lang/String;)V

    goto :goto_56

    .line 183
    :cond_4f
    iget-object p1, p0, Lapp/a17/assistant/MainActivity$1;->this$0:Lapp/a17/assistant/MainActivity;

    const-string v0, "I didn\u2019t catch that. Tap Talk to try again."

    # invokes: Lapp/a17/assistant/MainActivity;->voiceNote(Ljava/lang/String;)V
    invoke-static {p1, v0}, Lapp/a17/assistant/MainActivity;->access$1(Lapp/a17/assistant/MainActivity;Ljava/lang/String;)V

    .line 184
    :goto_56
    return-void
.end method

.method public onRmsChanged(F)V
    .registers 2

    .line 175
    return-void
.end method
