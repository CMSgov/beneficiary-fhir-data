moved {
  from = aws_cloudwatch_log_group.messages
  to   = module.log_group_messages.aws_cloudwatch_log_group.this
}

moved {
  from = aws_ecs_task_definition.this
  to   = module.task_definition.aws_ecs_task_definition.task
}
