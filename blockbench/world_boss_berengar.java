// Made with Blockbench 5.2.4
// Exported for Minecraft version 1.17 or later with Mojang mappings
// Paste this class into your mod and generate all required imports


public class world_boss_berengar<T extends Entity> extends EntityModel<T> {
	// This layer location should be baked with EntityRendererProvider.Context in the entity renderer and passed into this model's constructor
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation("modid", "world_boss_berengar"), "main");
	private final ModelPart head_with_neck;
	private final ModelPart head;
	private final ModelPart body_main;
	private final ModelPart body_1;
	private final ModelPart body_3;
	private final ModelPart body_2;
	private final ModelPart leg_r;
	private final ModelPart leg_r_1;
	private final ModelPart leg_r_2;
	private final ModelPart leg_l;
	private final ModelPart leg_l_1;
	private final ModelPart leg_l_2;
	private final ModelPart hand_r;
	private final ModelPart hand_r_1;
	private final ModelPart hand_r_2;
	private final ModelPart r_sword;
	private final ModelPart hand_l;
	private final ModelPart hand_l_1;
	private final ModelPart hand_l_2;
	private final ModelPart l_sword;

	public world_boss_berengar(ModelPart root) {
		this.head_with_neck = root.getChild("head_with_neck");
		this.head = this.head_with_neck.getChild("head");
		this.body_main = root.getChild("body_main");
		this.body_1 = this.body_main.getChild("body_1");
		this.body_3 = this.body_main.getChild("body_3");
		this.body_2 = this.body_main.getChild("body_2");
		this.leg_r = root.getChild("leg_r");
		this.leg_r_1 = this.leg_r.getChild("leg_r_1");
		this.leg_r_2 = this.leg_r.getChild("leg_r_2");
		this.leg_l = root.getChild("leg_l");
		this.leg_l_1 = this.leg_l.getChild("leg_l_1");
		this.leg_l_2 = this.leg_l.getChild("leg_l_2");
		this.hand_r = root.getChild("hand_r");
		this.hand_r_1 = this.hand_r.getChild("hand_r_1");
		this.hand_r_2 = this.hand_r.getChild("hand_r_2");
		this.r_sword = this.hand_r_2.getChild("r_sword");
		this.hand_l = root.getChild("hand_l");
		this.hand_l_1 = this.hand_l.getChild("hand_l_1");
		this.hand_l_2 = this.hand_l.getChild("hand_l_2");
		this.l_sword = this.hand_l_2.getChild("l_sword");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = new MeshDefinition();
		PartDefinition partdefinition = meshdefinition.getRoot();

		PartDefinition head_with_neck = partdefinition.addOrReplaceChild("head_with_neck", CubeListBuilder.create(), PartPose.offset(1.5F, -63.0F, 2.0F));

		PartDefinition cube_r1 = head_with_neck.addOrReplaceChild("cube_r1", CubeListBuilder.create().texOffs(200, 115).addBox(-6.0F, -8.0F, 1.0F, 9.0F, 10.0F, 5.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(1.0F, 3.0F, -3.0F, 0.3927F, 0.0F, 0.0F));

		PartDefinition head = head_with_neck.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(-0.5F, -5.0F, -2.0F));

		PartDefinition bandage_5_r1 = head.addOrReplaceChild("bandage_5_r1", CubeListBuilder.create().texOffs(204, 47).addBox(-3.0F, 5.0F, -2.25F, 2.0F, 8.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(200, 47).addBox(1.0F, 5.0F, -2.25F, 2.0F, 10.0F, 0.0F, new CubeDeformation(0.0F))
		.texOffs(162, 118).addBox(-7.0F, 5.0F, -2.25F, 2.0F, 12.0F, 0.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.25F, -2.0F, -4.0F, 0.0436F, 0.0F, 0.0F));

		PartDefinition cube_r2 = head.addOrReplaceChild("cube_r2", CubeListBuilder.create().texOffs(162, 130).addBox(-8.0F, -8.0F, -4.0F, 12.0F, 12.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(2.25F, -2.0F, -4.0F, 0.3927F, 0.0F, 0.0F));

		PartDefinition body_main = partdefinition.addOrReplaceChild("body_main", CubeListBuilder.create(), PartPose.offset(1.0F, -45.0F, 5.5F));

		PartDefinition body_1 = body_main.addOrReplaceChild("body_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r3 = body_1.addOrReplaceChild("cube_r3", CubeListBuilder.create().texOffs(98, 0).addBox(-15.0F, -9.0F, -8.5F, 30.0F, 18.0F, 17.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -9.0F, 0.0F, 0.0873F, 0.0F, 0.0F));

		PartDefinition body_3 = body_main.addOrReplaceChild("body_3", CubeListBuilder.create(), PartPose.offset(0.0F, 16.0045F, 0.7928F));

		PartDefinition cube_r4 = body_3.addOrReplaceChild("cube_r4", CubeListBuilder.create().texOffs(98, 58).addBox(-10.0F, -9.0F, -8.5F, 20.0F, 13.0F, 17.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 3.9955F, 0.2072F, 0.0436F, 0.0F, 0.0F));

		PartDefinition cube_r5 = body_3.addOrReplaceChild("cube_r5", CubeListBuilder.create().texOffs(98, 35).addBox(-11.0F, -9.0F, -9.5F, 22.0F, 4.0F, 19.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 5.4955F, 0.2072F, 0.0436F, 0.0F, 0.0F));

		PartDefinition body_2 = body_main.addOrReplaceChild("body_2", CubeListBuilder.create(), PartPose.offset(0.0F, 11.5F, 1.0F));

		PartDefinition cube_r6 = body_2.addOrReplaceChild("cube_r6", CubeListBuilder.create().texOffs(68, 118).addBox(-8.0F, -8.5F, -5.5F, 16.0F, 17.0F, 11.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, -6.0F, 0.0F, -0.1309F, 0.0F, 0.0F));

		PartDefinition leg_r = partdefinition.addOrReplaceChild("leg_r", CubeListBuilder.create(), PartPose.offset(-10.0F, -30.0F, 6.5F));

		PartDefinition leg_r_1 = leg_r.addOrReplaceChild("leg_r_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r7 = leg_r_1.addOrReplaceChild("cube_r7", CubeListBuilder.create().texOffs(140, 157).addBox(3.0F, -9.0F, -8.5F, 5.0F, 30.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-9.0F, 5.0F, 0.0F, -0.3054F, 0.0F, 0.0F));

		PartDefinition leg_r_2 = leg_r.addOrReplaceChild("leg_r_2", CubeListBuilder.create().texOffs(122, 118).addBox(-4.0F, 3.0F, -5.0F, 8.0F, 27.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(76, 184).addBox(4.0F, 4.0F, -4.0F, 4.0F, 22.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(174, 154).addBox(-8.0F, 4.0F, -4.0F, 4.0F, 22.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offset(-4.0F, 24.0F, -8.5F));

		PartDefinition leg_l = partdefinition.addOrReplaceChild("leg_l", CubeListBuilder.create(), PartPose.offset(12.0F, -30.0F, 6.5F));

		PartDefinition leg_l_1 = leg_l.addOrReplaceChild("leg_l_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r8 = leg_l_1.addOrReplaceChild("cube_r8", CubeListBuilder.create().texOffs(166, 88).addBox(-8.0F, -9.0F, -8.5F, 5.0F, 30.0F, 12.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(9.0F, 5.0F, 0.0F, -0.3054F, 0.0F, 0.0F));

		PartDefinition leg_l_2 = leg_l.addOrReplaceChild("leg_l_2", CubeListBuilder.create().texOffs(0, 146).addBox(-4.0F, 3.0F, -5.0F, 8.0F, 27.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(104, 184).addBox(-8.0F, 4.0F, -4.0F, 4.0F, 22.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(0, 185).addBox(4.0F, 4.0F, -4.0F, 4.0F, 22.0F, 10.0F, new CubeDeformation(0.0F)), PartPose.offset(4.0F, 24.0F, -8.5F));

		PartDefinition hand_r = partdefinition.addOrReplaceChild("hand_r", CubeListBuilder.create(), PartPose.offset(-14.0F, -56.5F, 5.5F));

		PartDefinition hand_r_1 = hand_r.addOrReplaceChild("hand_r_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r9 = hand_r_1.addOrReplaceChild("cube_r9", CubeListBuilder.create().texOffs(172, 58).addBox(-5.0F, -8.5F, -4.0F, 10.0F, 17.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-11.5F, 16.809F, 8.951F, 0.2618F, 0.0F, 0.0F));

		PartDefinition cube_r10 = hand_r_1.addOrReplaceChild("cube_r10", CubeListBuilder.create().texOffs(98, 88).addBox(-10.0F, -6.5F, -9.5F, 17.0F, 13.0F, 17.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-10.0F, 0.0F, 6.0F, 0.2618F, 0.0F, 0.0F));

		PartDefinition hand_r_2 = hand_r.addOrReplaceChild("hand_r_2", CubeListBuilder.create(), PartPose.offsetAndRotation(-11.5F, 28.1616F, 9.8686F, 0.3054F, 0.0F, 0.0F));

		PartDefinition cube_r11 = hand_r_2.addOrReplaceChild("cube_r11", CubeListBuilder.create().texOffs(192, 0).addBox(-4.0F, -8.5F, -3.0F, 8.0F, 19.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, -3.0F, -0.4363F, 0.0F, 0.0F));

		PartDefinition r_sword = hand_r_2.addOrReplaceChild("r_sword", CubeListBuilder.create().texOffs(174, 198).addBox(-2.5F, -3.0086F, -2.8695F, 5.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 0).addBox(-0.5F, -5.7586F, -57.8695F, 1.0F, 10.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(56, 198).addBox(-0.5F, -14.7586F, -61.8695F, 1.0F, 19.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(40, 146).addBox(-0.5F, 4.2414F, -61.8695F, 1.0F, 3.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(208, 47).addBox(-0.5F, -19.7586F, -57.8695F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(110, 146).addBox(-0.5F, -11.7586F, -53.8695F, 1.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(202, 154).addBox(-1.5F, -6.0086F, -9.8695F, 3.0F, 11.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(90, 146).addBox(-3.5F, -4.0086F, 8.1305F, 7.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(200, 83).addBox(-5.5F, -7.0086F, -5.8695F, 11.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(180, 35).addBox(-5.5F, 5.9914F, -2.8695F, 11.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(132, 184).addBox(-6.5F, -7.0086F, -2.8695F, 2.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(208, 198).addBox(4.5F, -7.0086F, -2.8695F, 2.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(76, 173).addBox(-2.5F, -2.5086F, 11.1305F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.6993F, -8.9537F, -0.4363F, 0.0F, 0.0F));

		PartDefinition hand_l = partdefinition.addOrReplaceChild("hand_l", CubeListBuilder.create(), PartPose.offset(16.0F, -56.5F, 5.5F));

		PartDefinition hand_l_1 = hand_l.addOrReplaceChild("hand_l_1", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition cube_r12 = hand_l_1.addOrReplaceChild("cube_r12", CubeListBuilder.create().texOffs(40, 173).addBox(-5.0F, -8.5F, -4.0F, 10.0F, 17.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(11.5F, 16.809F, 8.951F, 0.2618F, 0.0F, 0.0F));

		PartDefinition cube_r13 = hand_l_1.addOrReplaceChild("cube_r13", CubeListBuilder.create().texOffs(0, 116).addBox(-7.0F, -6.5F, -9.5F, 17.0F, 13.0F, 17.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(10.0F, 0.0F, 6.0F, 0.2618F, 0.0F, 0.0F));

		PartDefinition hand_l_2 = hand_l.addOrReplaceChild("hand_l_2", CubeListBuilder.create(), PartPose.offsetAndRotation(11.5F, 28.1616F, 9.8686F, 0.3054F, 0.0F, 0.0F));

		PartDefinition cube_r14 = hand_l_2.addOrReplaceChild("cube_r14", CubeListBuilder.create().texOffs(28, 198).addBox(-4.0F, -8.5F, -3.0F, 8.0F, 19.0F, 6.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 9.0F, -3.0F, -0.4363F, 0.0F, 0.0F));

		PartDefinition l_sword = hand_l_2.addOrReplaceChild("l_sword", CubeListBuilder.create().texOffs(132, 199).addBox(-2.5F, -3.0086F, -2.8695F, 5.0F, 5.0F, 12.0F, new CubeDeformation(0.0F))
		.texOffs(0, 58).addBox(-0.5F, -5.7586F, -57.8695F, 1.0F, 10.0F, 48.0F, new CubeDeformation(0.0F))
		.texOffs(66, 198).addBox(-0.5F, -14.7586F, -61.8695F, 1.0F, 19.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(90, 157).addBox(-0.5F, 4.2414F, -61.8695F, 1.0F, 3.0F, 24.0F, new CubeDeformation(0.0F))
		.texOffs(208, 65).addBox(-0.5F, -19.7586F, -57.8695F, 1.0F, 14.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(28, 185).addBox(-0.5F, -11.7586F, -53.8695F, 1.0F, 6.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(202, 169).addBox(-1.5F, -6.0086F, -9.8695F, 3.0F, 11.0F, 4.0F, new CubeDeformation(0.0F))
		.texOffs(180, 47).addBox(-3.5F, -4.0086F, 8.1305F, 7.0F, 8.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(200, 99).addBox(-5.5F, -7.0086F, -5.8695F, 11.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(174, 186).addBox(-5.5F, 5.9914F, -2.8695F, 11.0F, 2.0F, 10.0F, new CubeDeformation(0.0F))
		.texOffs(166, 199).addBox(4.5F, -7.0086F, -2.8695F, 2.0F, 13.0F, 2.0F, new CubeDeformation(0.0F))
		.texOffs(210, 130).addBox(-6.5F, -7.0086F, -2.8695F, 2.0F, 13.0F, 3.0F, new CubeDeformation(0.0F))
		.texOffs(192, 25).addBox(-2.5F, -2.5086F, 11.1305F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 13.6993F, -8.9537F, -0.4363F, 0.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 256, 256);
	}

	@Override
	public void setupAnim(Entity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {

	}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
		head_with_neck.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		body_main.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		leg_r.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		leg_l.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		hand_r.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
		hand_l.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
	}
}