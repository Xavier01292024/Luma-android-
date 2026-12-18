.class public final synthetic Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/TermuxPage;

.field public final synthetic f$1:I

.field public final synthetic f$2:Lorg/json/JSONObject;


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/TermuxPage;ILorg/json/JSONObject;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;->f$0:Lapp/a17/assistant/TermuxPage;

    iput p2, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;->f$1:I

    iput-object p3, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;->f$2:Lorg/json/JSONObject;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 4

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;->f$0:Lapp/a17/assistant/TermuxPage;

    iget v1, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;->f$1:I

    iget-object v2, p0, Lapp/a17/assistant/TermuxPage$$ExternalSyntheticLambda32;->f$2:Lorg/json/JSONObject;

    invoke-virtual {v0, v1, v2}, Lapp/a17/assistant/TermuxPage;->lambda$23$app-a17-assistant-TermuxPage(ILorg/json/JSONObject;)V

    return-void
.end method
