.class public final synthetic Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda1;
.super Ljava/lang/Object;
.source "D8$$SyntheticClass"

# interfaces
.implements Ljava/lang/Runnable;


# instance fields
.field public final synthetic f$0:Lapp/a17/assistant/MainActivity;

.field public final synthetic f$1:Ljava/lang/Exception;


# direct methods
.method public synthetic constructor <init>(Lapp/a17/assistant/MainActivity;Ljava/lang/Exception;)V
    .registers 3

    .line 0
    invoke-direct {p0}, Ljava/lang/Object;-><init>()V

    iput-object p1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda1;->f$0:Lapp/a17/assistant/MainActivity;

    iput-object p2, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda1;->f$1:Ljava/lang/Exception;

    return-void
.end method


# virtual methods
.method public final run()V
    .registers 3

    .line 0
    iget-object v0, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda1;->f$0:Lapp/a17/assistant/MainActivity;

    iget-object v1, p0, Lapp/a17/assistant/MainActivity$$ExternalSyntheticLambda1;->f$1:Ljava/lang/Exception;

    invoke-virtual {v0, v1}, Lapp/a17/assistant/MainActivity;->lambda$27$app-a17-assistant-MainActivity(Ljava/lang/Exception;)V

    return-void
.end method
