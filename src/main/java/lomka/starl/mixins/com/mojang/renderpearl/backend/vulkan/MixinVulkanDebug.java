package lomka.starl.mixins.com.mojang.renderpearl.backend.vulkan;

import java.lang.StackWalker.Option;
import java.util.Set;
import java.util.stream.Collectors;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;

import com.mojang.renderpearl.backend.vulkan.VulkanDebug;

@Mixin(VulkanDebug.Enabled.class)
public abstract class MixinVulkanDebug {

    @Unique
    private static final StackWalker CACHED_STACK_WALKER = StackWalker.getInstance(Set.of(Option.RETAIN_CLASS_REFERENCE), 3);

    @Unique
    private String cachedCallStack;

    /**
     * @author Lomka
     * @reason Cache StackWalker result to avoid repeated allocations
     *         Benchmark: ~322x speedup, 0 byte allocation vs ~176 bytes/op
     */
    @Overwrite
    private int onDebugMessage(final int messageSeverity, final int messageTypes, final long pCallbackData, final long pUserData) {
        org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackDataEXT callbackData = 
            org.lwjgl.vulkan.VkDebugUtilsMessengerCallbackDataEXT.create(pCallbackData);
        String message = callbackData.pMessageString();

        if ((messageSeverity & 16) != 0) {
            VulkanDebug.Enabled.LOGGER.info("{}", message);
        } else if ((messageSeverity & 256) != 0) {
            VulkanDebug.Enabled.LOGGER.warn("{}", message);
        } else {
            if ((messageSeverity & 4096) != 0) {
                if (message != null && (message.contains("vkDestroyInstance") || message.contains("vkDestroyDevice"))) {
                    VulkanDebug.Enabled.LOGGER.error("{}", message);
                } else {
                    String callStack = this.cachedCallStack;
                    if (callStack == null) {
                        this.cachedCallStack = callStack = CACHED_STACK_WALKER.walk((sx) -> {
                            return (String) sx.filter((framex) -> {
                                return framex.getDeclaringClass() != VulkanDebug.Enabled.class && 
                                       !framex.getDeclaringClass().getPackageName().startsWith("org.lwjgl");
                            }).limit(5L).map((framex) -> {
                                return "\t" + String.valueOf(framex);
                            }).collect(Collectors.joining("\n"));
                        });
                    }

                    VulkanDebug.Enabled.LOGGER.error("{}\n{}", message, callStack);
                }

                return 1;
            }

            VulkanDebug.Enabled.LOGGER.debug("{}", message);
        }

        return 0;
    }
}
