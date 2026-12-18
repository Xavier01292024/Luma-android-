.class public final synthetic Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/MainActivity;

.field public final synthetic f$1:Z

.field public final synthetic f$2:Ljava/lang/String;


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/MainActivity;ZLjava/lang/String;)V
    .registers 4

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;->f$0:Lapp/a17/assistant/MainActivity;

    iput-boolean p2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;->f$1:Z

    iput-object p3, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;->f$2:Ljava/lang/String;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 4

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;->f$0:Lapp/a17/assistant/MainActivity;

    iget-boolean v1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;->f$1:Z

    iget-object v2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda29;->f$2:Ljava/lang/String;

    invoke-virtual {v0, v1, v2}, Lapp/a17/assistant/MainActivity;->lambda$24$app-a17-assistant-MainActivity(ZLjava/lang/String;)V

    return-void
.end method
